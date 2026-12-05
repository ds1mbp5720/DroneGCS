package lee.project.dronegcs.core.video.source

import android.content.Context
import android.graphics.Bitmap
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.FramePool
import lee.project.dronegcs.core.video.frame.VideoFrame
import kotlin.concurrent.thread

/**
 * 영상 파일을 실시간 속도로 반복 재생한다. 전용 스레드의 동기 MediaCodec(Surface 없이 ByteBuffer 출력).
 * nowNs 는 port Clock — 프레임 시각이 안전 판정과 같은 시계를 쓴다.
 */
class FileVideoReader(
    private val context: Context,
    private val uri: Uri,
    private val nowNs: () -> Long,
    private val onDecoded: (frame: VideoFrame, decodeLatencyMs: Float) -> Unit,
    private val onError: (Throwable) -> Unit,
) : FrameSource, AutoCloseable {
    private val _frames = MutableStateFlow<VideoFrame?>(null)
    override val frames: StateFlow<VideoFrame?> = _frames.asStateFlow()

    @Volatile private var running = false
    private var worker: Thread? = null

    fun start() {
        check(worker == null) { "이미 시작됨" }
        running = true
        worker = thread(name = "file-video") {
            try { decodeLoop() } catch (e: Exception) { if (running) onError(e) }
        }
    }

    override fun close() {
        running = false
        worker?.join(1_000)
    }

    private fun decodeLoop() {
        val extractor = MediaExtractor().apply { setDataSource(context, uri, null) }
        val track = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("video/")
        }
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        }
        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(format, null, null, 0)
        codec.start()

        val queuedNs = HashMap<Long, Long>()        // presentationTimeUs → 입력 시각 (디코딩 지연)
        val info = MediaCodec.BufferInfo()
        var pool: FramePool? = null
        var argb = IntArray(0)
        var inputDone = false
        var firstPtsUs = -1L
        var playStartNs = 0L
        try {
            while (running) {
                if (!inputDone) {
                    val i = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (i >= 0) {
                        val n = extractor.readSampleData(codec.getInputBuffer(i)!!, 0)
                        if (n < 0) {
                            codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            queuedNs[extractor.sampleTime] = nowNs()
                            codec.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (o < 0) continue
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {   // 끝 → 처음부터 반복
                    codec.releaseOutputBuffer(o, false)
                    codec.flush()
                    extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    queuedNs.clear(); inputDone = false; firstPtsUs = -1L
                    continue
                }
                val decodedNs = nowNs()
                val latencyMs = queuedNs.remove(info.presentationTimeUs)?.let { (decodedNs - it) / 1e6f } ?: 0f

                // 파일은 디코딩이 영상보다 빠르다 — 표시 시각까지 기다려 실시간 속도로 낸다
                if (firstPtsUs < 0) { firstPtsUs = info.presentationTimeUs; playStartNs = decodedNs }
                val waitMs = (playStartNs + (info.presentationTimeUs - firstPtsUs) * 1_000 - nowNs()) / 1_000_000
                if (waitMs > 0) Thread.sleep(waitMs)

                codec.getOutputImage(o)?.use { image ->
                    val w = image.cropRect.width(); val h = image.cropRect.height()
                    val p = pool?.takeIf { it.width == w && it.height == h }
                        ?: FramePool(w, h).also { pool = it; argb = IntArray(w * h) }   // 해상도가 바뀌면 새 풀
                    val buf = p.claim()
                    if (buf != null) {                                                 // null = 풀 고갈 → 드롭
                        image.toArgb(argb)
                        buf.bitmap.setPixels(argb, 0, w, 0, 0, w, h)
                        // 파일은 표시 시각에 낸 순간을 도착 시각으로 본다 (RTP 는 디코딩 완료 시각)
                        val frame = buf.publish(arrivalNs = nowNs(), rtpTimestamp = null)
                        _frames.swap(frame)?.release()                         // 이전 프레임의 생산자 참조를 놓는다
                        onDecoded(frame, latencyMs)
                    }
                }
                codec.releaseOutputBuffer(o, false)
            }
        } finally {
            codec.stop(); codec.release(); extractor.release()
            _frames.swap(null)?.release()
        }
    }

    private fun MutableStateFlow<VideoFrame?>.swap(next: VideoFrame?): VideoFrame? {
        val prev = value
        value = next
        return prev
    }

    private companion object {
        const val TIMEOUT_US = 10_000L
    }
}

/** YUV_420_888 → ARGB (BT.601 limited range). crop 영역만. ponytail: CPU 변환 — 해상도를 올리면 GL 경로(§7 고도화). */
private fun Image.toArgb(out: IntArray) {
    val crop = cropRect
    val (yP, uP, vP) = planes
    val yBuf = yP.buffer; val uBuf = uP.buffer; val vBuf = vP.buffer
    val yRow = yP.rowStride; val uvRow = uP.rowStride; val uvPix = uP.pixelStride
    val w = crop.width()
    for (j in 0 until crop.height()) {
        val yy = j + crop.top
        for (i in 0 until w) {
            val xx = i + crop.left
            val c = ((yBuf.get(yy * yRow + xx).toInt() and 0xFF) - 16).coerceAtLeast(0) * 298
            val uv = (yy / 2) * uvRow + (xx / 2) * uvPix
            val u = (uBuf.get(uv).toInt() and 0xFF) - 128
            val v = (vBuf.get(uv).toInt() and 0xFF) - 128
            val r = ((c + 409 * v + 128) shr 8).coerceIn(0, 255)
            val g = ((c - 100 * u - 208 * v + 128) shr 8).coerceIn(0, 255)
            val b = ((c + 516 * u + 128) shr 8).coerceIn(0, 255)
            out[j * w + i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}
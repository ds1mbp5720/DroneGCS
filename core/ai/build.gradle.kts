import java.io.File
import java.net.HttpURLConnection
import java.net.URI

// LiteRT + 모델 내려받기 태스크
plugins {
    alias(libs.plugins.dronegcs.android.library)
}

dependencies {
    implementation(libs.litert)
    implementation(libs.litert.gpu)
}

val modelUrl =
    "https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite"
val modelFile = layout.projectDirectory.file("src/main/assets/efficientdet_lite0.tflite")

tasks.register("downloadDetectionModel") {
    val url = modelUrl
    val outFile: File = modelFile.asFile

    outputs.file(outFile)
    onlyIf {
        !outFile.exists() || outFile.length() == 0L
    }

    doLast {
        outFile.parentFile.mkdirs()
        val tempFile = File(outFile.parentFile, "${outFile.name}.part")

        try {
            val conn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
            }
            try {
                check(conn.responseCode in 200..299) {
                    "모델 다운로드 실패: HTTP ${conn.responseCode}"
                }
                conn.inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                check(tempFile.length() > 0L) { "다운로드된 모델 파일이 비어 있습니다." }
                if (outFile.exists()) outFile.delete()
                check(tempFile.renameTo(outFile)) { "임시 모델 파일 이동 실패" }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }
}

tasks.named("preBuild") {
    dependsOn("downloadDetectionModel")
}
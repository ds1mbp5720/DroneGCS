package lee.project.dronegcs.time

import android.util.Log
import lee.project.dronegcs.domain.port.Logger

class AndroidLogger : Logger {
    override fun i(tag: String, msg: String) {
        Log.i(tag, msg)
    }

    override fun w(tag: String, msg: String, error: Throwable?) {
        Log.w(tag, msg, error)
    }
}
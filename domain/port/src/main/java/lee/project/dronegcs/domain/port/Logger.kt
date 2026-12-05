package lee.project.dronegcs.domain.port

public interface Logger {
    public fun i(tag: String, msg: String)
    public fun w(tag: String, msg: String, error: Throwable? = null)
}
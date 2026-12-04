// 모든 convention 이 함께 쓰는 값
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension

internal const val BASE_PACKAGE = "lee.project.dronegcs"

internal val Project.libs get() = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

// :domain:port-ui → lee.project.dronegcs.domain.portui
internal val Project.modulePackage get() = BASE_PACKAGE + path.replace(':', '.').replace("-", "")
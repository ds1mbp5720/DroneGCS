package lee.project.dronegcs.core.testing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MainDispatcherRuleTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun Main_에서_띄운_코루틴이_테스트_디스패처에서_바로_돈다() {
        // viewModelScope 와 같은 구성 (SupervisorJob + Dispatchers.Main.immediate)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        var ran = false
        scope.launch { ran = true }
        assertTrue(ran)
        scope.cancel()
    }
}
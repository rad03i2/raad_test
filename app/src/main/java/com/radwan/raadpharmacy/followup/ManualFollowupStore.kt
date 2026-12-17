package com.radwan.raadpharmacy.followup

import android.content.Context
import androidx.work.*
import com.radwan.raadpharmacy.cloud.CloudUiEvents
import com.radwan.raadpharmacy.cloud.SupabaseProvider
import com.radwan.raadpharmacy.shopping.MedicineShoppingStore
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal data class ManualFollowupState(val identity: FollowupIdentity?=null,val cases: List<ManualFollowupCase> = emptyList(),val pending: Int=0,val error: String?=null)

/** Separate queue, worker and realtime table. Financial sync and notification jobs are untouched. */
internal class ManualFollowupStore internal constructor(context: Context,
    private val clientOverride: SupabaseClient?=null,
    private val identityOverride: (() -> FollowupIdentity?)?=null,
    internal val local: ManualFollowupLocal=ManualFollowupLocal(context),
    private val enqueue: ()->Unit={FollowupSyncWorker.enqueue(context.applicationContext)}) {
    private val app=context.applicationContext
    private val client get()=clientOverride ?: SupabaseProvider.client
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private val started=AtomicBoolean(false)
    private val signals=Channel<Unit>(Channel.CONFLATED)
    private val cache=Mutex()
    private val network=Mutex()
    private val mutable=MutableStateFlow(ManualFollowupState())
    @Volatile private var lastPulled=0L
    val state=mutable.asStateFlow()
    @Volatile var visible=false
    fun identity(): FollowupIdentity? = if(identityOverride!=null) identityOverride.invoke()
        else MedicineShoppingStore.get(app).identity()?.let {FollowupIdentity(it.owner,it.pharmacy)}
    private fun verify(owner: FollowupIdentity) {check(identity()==owner && client.auth.currentSessionOrNull()?.user?.id==owner.owner) {"FOLLOWUP_SESSION_CHANGED"}}
    private fun publish(error: String?=null) {
        val owner=identity()
        mutable.value=ManualFollowupState(owner,owner?.let(local::list).orEmpty(),0,error)
    }
    fun start() {
        if(!started.compareAndSet(false,true)) return
        request()
    }
    fun request() { scope.launch { cache.withLock { publish() } } }
    suspend fun add(expected: FollowupIdentity,cases: List<ManualFollowupCase>) = withContext(Dispatchers.IO) {
        cache.withLock {check(identity()==expected) {"تغيّر حساب الصيدلية. أعد فتح الشاشة."};local.add(expected,cases);publish()}
    }
    suspend fun sync(): Boolean { cache.withLock { publish() }; return true }
    companion object {
        @Volatile private var instance: ManualFollowupStore?=null
        fun get(context: Context)=instance ?: synchronized(this) {instance ?: ManualFollowupStore(context.applicationContext).also {instance=it}}
    }
}

class FollowupSyncWorker(context: Context,params: WorkerParameters): CoroutineWorker(context,params) {
    override suspend fun doWork(): Result = if(ManualFollowupStore.get(applicationContext).sync()) Result.success() else Result.retry()
    companion object {
        fun enqueue(context: Context) {
            val work=OneTimeWorkRequestBuilder<FollowupSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork("raad-manual-followup-v27",ExistingWorkPolicy.APPEND_OR_REPLACE,work)
        }
    }
}

@file:OptIn(DexKitExperimentalApi::class)

package io.github.a092devs.nexfusion

import android.app.Application
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModuleInterface
import io.github.a092devs.nexfusion.morphe.Fingerprint
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.DexKitCacheBridge
import org.luckypray.dexkit.annotations.DexKitExperimentalApi
import org.luckypray.dexkit.result.ClassData
import org.luckypray.dexkit.result.FieldData
import org.luckypray.dexkit.result.MethodData
import org.luckypray.dexkit.wrap.DexClass
import org.luckypray.dexkit.wrap.DexField
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Constructor
import java.lang.reflect.Member
import java.lang.reflect.Method
import kotlin.reflect.KProperty0

typealias FindFunc = DexKitBridge.() -> Any
typealias FindClassFunc = DexKitBridge.() -> ClassData
typealias FindClassListFunc = DexKitBridge.() -> List<ClassData>
typealias FindMethodFunc = DexKitBridge.() -> MethodData
typealias FindMethodListFunc = DexKitBridge.() -> List<MethodData>
typealias FindFieldFunc = DexKitBridge.() -> FieldData
typealias FindFieldListFunc = DexKitBridge.() -> List<FieldData>

fun patch(
    name: String = "",
    description: String = "",
    use: Boolean = name.isEmpty() || name.startsWith("<"),
    func: PatchExecutor.() -> Unit
) =
    Patch(name, description, if (name.isEmpty() || name.startsWith("<")) true else use, func)

open class Patch(
    open val name: String,
    open val description: String,
    open val use: Boolean,
    open val run: PatchExecutor.() -> Unit
)

abstract class IHook(val xposed: XposedInterface) : XposedInterface by xposed {
    abstract val classLoader: ClassLoader

    open fun onHookRegistered() {}

    fun DexMethod.hookMethod(callback: XC_MethodHook) {
        toMember().hookMethod(callback)
        onHookRegistered()
    }

    fun DexMethod.hookMethod(block: HookDsl<IHookCallback>.() -> Unit) {
        toMember().hookMethod(block)
        onHookRegistered()
    }

    fun DexClass.toClass() = getInstance(classLoader)
    fun DexMethod.toMethod(): Method {
        var clz = classLoader.loadClass(className)
        do {
            return XposedHelpers.findMethodExactIfExists(clz, name, *paramTypeNames.toTypedArray())
                ?: continue
        } while (clz.superclass.also { clz = it } != null)
        throw NoSuchMethodException("Method $this not found")
    }

    fun DexMethod.toConstructor(): Constructor<*> {
        var clz = classLoader.loadClass(className)
        do {
            return XposedHelpers.findConstructorExactIfExists(clz, *paramTypeNames.toTypedArray())
                ?: continue
        } while (clz.superclass.also { clz = it } != null)
        throw NoSuchMethodException("Method $this not found")
    }

    fun DexMethod.toMember(): Member {
        return when {
            isMethod -> toMethod()
            isConstructor -> toConstructor()
            else -> throw NotImplementedError()
        }
    }

    fun DexField.toField() = getFieldInstance(classLoader)

    override fun getApiVersion(): Int = xposed.apiVersion
}

class DependedHookFailedException(
    subHookName: String, exception: Throwable
) : Exception("Depended hook $subHookName failed.", exception)

/**
 * Raised when a finder finds no anchor or the anchor's lookup fails. Thrown instead of letting a
 * null reach DexKit, whose cache layer does not accept one (it fails with a bare
 * NullPointerException that names neither the fingerprint nor the app).
 */
class FingerprintNotFoundException(key: String, cause: Throwable? = null) :
    Exception("Fingerprint $key not found", cause)

enum class PatchStatus {
    APPLIED,
    PARTIAL,
    FAILED,
    UNSUPPORTED,
    SKIPPED,
    DISABLED,
}

data class PatchOutcome(
    val name: String,
    val bundleName: String,
    val status: PatchStatus,
    val details: List<String> = emptyList(),
    val hooksRegistered: Int = 0,
)

internal class PatchTracker {
    val missingFingerprints = linkedSetOf<String>()
    val partialReasons = linkedSetOf<String>()
    var unsupportedReason: String? = null
    var skippedReason: String? = null
    var hooksRegistered: Int = 0
}

/**
 * Applies the patches of one [PatchBundle] to the hooked app.
 *
 * Patches run as extension functions of this class, so everything here is available inside `patch { }`.
 */
open class PatchExecutor(
    val appContext: Application,
    val lpparam: XposedModuleInterface.PackageReadyParam,
    xposed: XposedInterface,
    /** The bundle the executed patches come from. */
    val bundle: BundleInfo,
    val dexkit: DexKitCacheBridge.RecyclableBridge,
    val sessionAppliedPatches: MutableSet<String>? = null,
    private val negativeCache: SharedPrefCache? = null,
) : IHook(xposed) {
    override val classLoader = lpparam.classLoader

    private val patchPreferences = runCatching { xposed.getRemotePreferences(lpparam.packageName) }.getOrNull()
    private val localPreferences by lazy {
        runCatching {
            appContext.getSharedPreferences("nexfusion_patch_prefs_${bundle.id}", Application.MODE_PRIVATE)
        }.getOrNull()
    }
    private val dpsPreferences by lazy {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            runCatching {
                appContext.createDeviceProtectedStorageContext()
                    ?.getSharedPreferences("nexfusion_patch_prefs_${bundle.id}", Application.MODE_PRIVATE)
            }.getOrNull()
        } else null
    }

    private val appliedPatches = mutableSetOf<Patch>()
    internal val failedPatches = mutableListOf<Patch>()
    internal val patchOutcomes = mutableListOf<PatchOutcome>()
    private val trackerStack = ArrayDeque<PatchTracker>()

    private fun currentTracker(): PatchTracker? = trackerStack.lastOrNull()

    fun reportHookRegistered() {
        currentTracker()?.let { it.hooksRegistered++ }
    }

    override fun onHookRegistered() {
        reportHookRegistered()
    }

    fun reportPartial(reason: String) {
        currentTracker()?.partialReasons?.add(reason)
    }

    fun reportUnsupported(reason: String) {
        currentTracker()?.unsupportedReason = reason
    }

    fun reportSkipped(reason: String) {
        currentTracker()?.skippedReason = reason
    }

    internal fun executePatches(patches: Array<Patch>) {
        val remoteAll: Map<String, *>? = runCatching { patchPreferences?.all }.getOrNull()
        val effectiveLocalPrefs = localPreferences ?: dpsPreferences
        val localAll: Map<String, *>? = runCatching {
            localPreferences?.all?.takeIf { it.isNotEmpty() } ?: dpsPreferences?.all
        }.getOrNull()
        val localEditor = effectiveLocalPrefs?.edit()
        val dpsEditor = if (localPreferences != null) dpsPreferences?.edit() else null
        var hasLocalEdits = false

        patches.forEach { hook ->
            if (appliedPatches.contains(hook)) return@forEach
            val prefKey = patchPreferenceKey(bundle.id, hook.name)
            val isEnabled = runCatching {
                val localTime = (localAll?.get("${prefKey}_timestamp") as? Number)?.toLong() ?: 0L
                val remoteTime = (remoteAll?.get("${prefKey}_timestamp") as? Number)?.toLong() ?: 0L
                if (localTime > 0L && localTime >= remoteTime) {
                    (localAll?.get(prefKey) as? Boolean) ?: hook.use
                } else if (remoteAll != null && remoteAll.containsKey(prefKey)) {
                    val remoteVal = (remoteAll[prefKey] as? Boolean) ?: hook.use
                    localEditor?.putBoolean(prefKey, remoteVal)
                    dpsEditor?.putBoolean(prefKey, remoteVal)
                    hasLocalEdits = true
                    remoteVal
                } else {
                    (localAll?.get(prefKey) as? Boolean) ?: hook.use
                }
            }.getOrNull() ?: (localAll?.get(prefKey) as? Boolean) ?: hook.use

            if (!isEnabled) {
                patchOutcomes += PatchOutcome(hook.name, bundle.name, PatchStatus.DISABLED)
                PatcherLog.state { "${bundle.id}: patch '${hook.name}' is DISABLED by user preference" }
                return@forEach
            }

            // Multi-source conflict prevention: skip duplicates already applied in this session
            if (hook.name.isNotEmpty() && !hook.name.startsWith("<")) {
                if (sessionAppliedPatches != null && sessionAppliedPatches.contains(hook.name)) {
                    patchOutcomes += PatchOutcome(hook.name, bundle.name, PatchStatus.SKIPPED, listOf("duplicate"))
                    PatcherLog.info { "Duplicate patch '${hook.name}' from bundle '${bundle.name}' skipped (already applied by prior bundle)" }
                    return@forEach
                }
            }

            val patchStartTime = System.currentTimeMillis()
            val tracker = PatchTracker()
            trackerStack.addLast(tracker)
            val result = try {
                runCatching { hook.run(this) }
            } finally {
                trackerStack.removeLastOrNull()
            }
            result.onFailure { err ->
                val duration = System.currentTimeMillis() - patchStartTime
                val details = (tracker.missingFingerprints + tracker.partialReasons + listOfNotNull(err.message ?: err.javaClass.simpleName)).distinct()
                PatcherLog.error(err) {
                    "${bundle.id}: patch '${hook.name}' FAILED in ${duration}ms: ${err.message ?: err.javaClass.simpleName}"
                }
                failedPatches.add(hook)
                patchOutcomes += PatchOutcome(hook.name, bundle.name, PatchStatus.FAILED, details, tracker.hooksRegistered)
            }.onSuccess {
                val duration = System.currentTimeMillis() - patchStartTime
                val missing = tracker.missingFingerprints.toList()
                val partials = tracker.partialReasons.toList()
                val status = when {
                    tracker.unsupportedReason != null -> PatchStatus.UNSUPPORTED
                    tracker.skippedReason != null -> PatchStatus.SKIPPED
                    missing.isNotEmpty() || partials.isNotEmpty() -> {
                        if (tracker.hooksRegistered == 0 && hook.name.isNotEmpty() && !hook.name.startsWith("<")) {
                            PatchStatus.UNSUPPORTED
                        } else {
                            PatchStatus.PARTIAL
                        }
                    }
                    else -> PatchStatus.APPLIED
                }
                val details = buildList {
                    tracker.unsupportedReason?.let { add(it) }
                    tracker.skippedReason?.let { add(it) }
                    missing.forEach { add("missing:$it") }
                    addAll(partials)
                }
                patchOutcomes += PatchOutcome(hook.name, bundle.name, status, details, tracker.hooksRegistered)
                appliedPatches.add(hook)
                if (hook.name.isNotEmpty() && !hook.name.startsWith("<")) {
                    sessionAppliedPatches?.add(hook.name)
                }
                when (status) {
                    PatchStatus.PARTIAL -> PatcherLog.warn {
                        "${bundle.id}: patch '${hook.name}' PARTIAL in ${duration}ms (${details.joinToString()})"
                    }
                    PatchStatus.UNSUPPORTED -> PatcherLog.warn {
                        "${bundle.id}: patch '${hook.name}' UNSUPPORTED in ${duration}ms (${details.joinToString()})"
                    }
                    PatchStatus.SKIPPED -> PatcherLog.info {
                        "${bundle.id}: patch '${hook.name}' SKIPPED in ${duration}ms (${details.joinToString()})"
                    }
                    else -> PatcherLog.state {
                        "${bundle.id}: applied patch '${hook.name}' in ${duration}ms"
                    }
                }
            }
        }
        if (hasLocalEdits) {
            localEditor?.apply()
            dpsEditor?.apply()
        }
    }

    internal fun closeDexKit() = dexkit.close()

    fun dependsOn(vararg patches: Patch) {
        patches.forEach { hook ->
            if (appliedPatches.contains(hook)) return@forEach
            runCatching { (hook.run(this)) }.onFailure { err ->
                throw DependedHookFailedException(hook.name, err)
            }.onSuccess {
                appliedPatches.add(hook)
            }
        }
    }

    val KProperty0<FindMethodFunc>.dexMethod
        get() = getDexMethod(this.name, this.get())

    val KProperty0<FindMethodFunc>.method
        get() = dexMethod.toMethod()

    val KProperty0<FindMethodFunc>.constructor
        get() = dexMethod.toConstructor()

    val KProperty0<FindMethodFunc>.member
        get() = dexMethod.toMember()

    val KProperty0<FindMethodFunc>.memberOrNull
        get() = runCatching { this.member }.getOrNull()

    fun KProperty0<FindMethodFunc>.hookMethod(block: HookDsl<IHookCallback>.() -> Unit) {
        dexMethod.hookMethod(block)
    }

    fun KProperty0<FindMethodFunc>.hookMethod(callback: XC_MethodHook) {
        dexMethod.hookMethod(callback)
    }

    val KProperty0<FindMethodListFunc>.dexMethodList
        get() = getDexMethods(this.name, this.get())

    val KProperty0<FindFieldListFunc>.dexFieldList
        get() = getDexFields(this.name, this.get())

    val KProperty0<FindFieldFunc>.dexField
        get() = getDexField(this.name, this.get())

    val KProperty0<FindFieldFunc>.field
        get() = dexField.toField()

    val KProperty0<FindFieldFunc>.declaredClass
        get() = classLoader.loadClass(dexField.declaredClassName)

    val KProperty0<FindFieldFunc>.type
        get() = classLoader.loadClass(dexField.className)

    val KProperty0<FindClassFunc>.dexClass
        get() = getDexClass(this.name, this.get())

    val KProperty0<FindClassFunc>.clazz
        get() = dexClass.toClass()

    val KProperty0<FindClassListFunc>.dexClassList
        get() = getDexClasses(this.name, this.get())

    // Fingerprint object extensions

    private val Fingerprint.cacheKey
        get() = this::class.simpleName ?: error("Anonymous Fingerprint has no cache key")

    fun Fingerprint.hookMethod(block: HookDsl<IHookCallback>.() -> Unit) {
        getDexMethod(cacheKey) { this@hookMethod.run() }.hookMethod(block)
    }

    fun Fingerprint.hookMethod(callback: XC_MethodHook) {
        getDexMethod(cacheKey) { this@hookMethod.run() }.hookMethod(callback)
    }

    fun Fingerprint.hookAllMethods(block: HookDsl<IHookCallback>.() -> Unit) {
        val methods = getDexMethods(cacheKey) { this@hookAllMethods.matchAllOrNull()?.map { it.method } ?: emptyList() }
        methods.forEach { it.hookMethod(block) }
    }

    fun Fingerprint.hookAllMethods(callback: XC_MethodHook) {
        val methods = getDexMethods(cacheKey) { this@hookAllMethods.matchAllOrNull()?.map { it.method } ?: emptyList() }
        methods.forEach { it.hookMethod(callback) }
    }

    val Fingerprint.dexMethod get() = getDexMethod(cacheKey) { this@dexMethod.run() }

    val Fingerprint.member get() = dexMethod.toMember()

    val Fingerprint.memberOrNull get() = runCatching { this.member }.getOrNull()

    val Fingerprint.method get() = dexMethod.toMethod()

    val Fingerprint.declaredClass get() = classLoader.loadClass(dexMethod.declaredClassName)

    val Fingerprint.constructor get() = dexMethod.toConstructor()

    private inline fun <reified T : Any> wrapFind(
        key: String,
        crossinline funcFunc: DexKitBridge.() -> T,
        crossinline serializer: (T) -> String
    ): DexKitBridge.() -> T {
        return {
            val start = System.currentTimeMillis()
            val result = try {
                funcFunc()
            } catch (e: Exception) {
                val dt = System.currentTimeMillis() - start
                currentTracker()?.missingFingerprints?.add(key)
                PatcherLog.error(e) { "Fingerprint $key not found in ${dt}ms" }
                throw FingerprintNotFoundException(key, e)
            }
            val dt = System.currentTimeMillis() - start
            if (dt > 20) {
                PatcherLog.info { "$key Matches in ${dt}ms: ${serializer(result)}" }
            } else {
                PatcherLog.info { "$key Matches: ${serializer(result)}" }
            }
            result
        }
    }

    private inline fun <reified T : Any> wrapFindList(
        key: String,
        crossinline funcFunc: DexKitBridge.() -> List<T>,
        crossinline serializer: (T) -> String
    ): DexKitBridge.() -> List<T> {
        return {
            try {
                funcFunc().also {
                    PatcherLog.info { "$key Matches: ${it.joinToString { serializer(it) }}" }
                }
            } catch (e: Exception) {
                currentTracker()?.missingFingerprints?.add(key)
                PatcherLog.warn(e) { "Fingerprint $key Not Found" }
                emptyList()
            }
        }
    }

    private inline fun getDexClass(
        key: String, crossinline findFunc: DexKitBridge.() -> ClassData
    ): DexClass {
        val missKey = "${bundle.id}:miss:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            currentTracker()?.missingFingerprints?.add(key)
            throw FingerprintNotFoundException(key)
        }
        return try {
            dexkit.getClassDirectOrNull(key, wrapFind(key, findFunc) { it.descriptor })
                ?: throw FingerprintNotFoundException(key)
        } catch (e: FingerprintNotFoundException) {
            negativeCache?.putString(missKey, "1")
            throw e
        }
    }

    private inline fun getDexClasses(
        key: String, crossinline findFunc: DexKitBridge.() -> List<ClassData>
    ): List<DexClass> {
        val missKey = "${bundle.id}:misslist:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            return emptyList()
        }
        val res = dexkit.getClassesDirectOrEmpty(key, wrapFindList(key, findFunc) { it.descriptor })
        if (res.isEmpty()) {
            negativeCache?.putString(missKey, "1")
        }
        return res
    }

    private inline fun getDexMethod(
        key: String, crossinline findFunc: DexKitBridge.() -> MethodData
    ): DexMethod {
        val missKey = "${bundle.id}:miss:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            currentTracker()?.missingFingerprints?.add(key)
            throw FingerprintNotFoundException(key)
        }
        return try {
            dexkit.getMethodDirectOrNull(key, wrapFind(key, findFunc) { it.descriptor })
                ?: throw FingerprintNotFoundException(key)
        } catch (e: FingerprintNotFoundException) {
            negativeCache?.putString(missKey, "1")
            throw e
        }
    }

    private inline fun getDexField(
        key: String, crossinline findFunc: DexKitBridge.() -> FieldData
    ): DexField {
        val missKey = "${bundle.id}:miss:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            currentTracker()?.missingFingerprints?.add(key)
            throw FingerprintNotFoundException(key)
        }
        return try {
            dexkit.getFieldDirectOrNull(key, wrapFind(key, findFunc) { it.descriptor })
                ?: throw FingerprintNotFoundException(key)
        } catch (e: FingerprintNotFoundException) {
            negativeCache?.putString(missKey, "1")
            throw e
        }
    }

    private inline fun getDexMethods(
        key: String, crossinline findFunc: DexKitBridge.() -> List<MethodData>
    ): List<DexMethod> {
        val missKey = "${bundle.id}:misslist:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            return emptyList()
        }
        val res = dexkit.getMethodsDirectOrEmpty(key, wrapFindList(key, findFunc) { it.descriptor })
        if (res.isEmpty()) {
            negativeCache?.putString(missKey, "1")
        }
        return res
    }

    private inline fun getDexFields(
        key: String, crossinline findFunc: DexKitBridge.() -> List<FieldData>
    ): List<DexField> {
        val missKey = "${bundle.id}:misslist:$key"
        if (negativeCache?.getString(missKey, null) == "1") {
            return emptyList()
        }
        val res = dexkit.getFieldsDirectOrEmpty(key, wrapFindList(key, findFunc) { it.descriptor })
        if (res.isEmpty()) {
            negativeCache?.putString(missKey, "1")
        }
        return res
    }
}

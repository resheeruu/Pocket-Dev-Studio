/** Phase 12: Plugin platform API.
 *  Defines the contract for third-party and first-party plugins.
 *  Plugins extend functionality without modifying core application code.
 */
interface PluginApi {
    /** Unique plugin identifier. */
    val id: String
    /** Plugin name. */
    val name: String
    /** Plugin version, semver compatible. */
    val version: String
    /** Plugin capabilities/declarations. */
    val capabilities: PluginCapabilities
    /** Whether the plugin is currently enabled. */
    val isEnabled: Boolean
    /** Risk tier of the plugin (0=read-only, 1=reversible, 2=external, 3=destructive). */
    val riskTier: Int
    /** Plugin entry point for capability initialization. */
    fun init(context: PluginContext)
    /** Called when the plugin is enabled or disabled. */
    fun onStateChange(enabled: Boolean)
    /** Release resources and undo state. */
    fun dispose()
}

/** Plugin capabilities declarations. */
data class PluginCapabilities(
    var canEditFiles: Boolean = false,
    var canRunCommands: Boolean = false,
    var canNetworkAccess: Boolean = false,
    var canInstallPackages: Boolean = false,
    var canAccessSensitiveData: Boolean = false
) : Cloneable<PluginCapabilities> {
    override fun clone(): PluginCapabilities = PluginCapabilities(
        canEditFiles = canEditFiles,
        canRunCommands = canRunCommands,
        canNetworkAccess = canNetworkAccess,
        canInstallPackages = canInstallPackages,
        canAccessSensitiveData = canAccessSensitiveData
    )
} .also { given }

/** Plugin execution context provided by the framework. */
interface PluginContext {
    val pluginId: String
    val appWorkspace: String
    val requestApproval(tier: Int, command: String, args: Map<String, String>): Boolean
    val warn(resource: String, message: String)
    val log(level: String, message: String, data: Map<String, Any?>?)
}

/** Plugin metadata read from manifest. */
data class PluginManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val author: String = "",
    val capabilities: PluginCapabilities = PluginCapabilities(),
    val riskTier: Int = 0,
    val requiredApiVersion: String = "1.0",
    val defaultEnabled: Boolean = false,
    val system: Boolean = false,
    val files: List<PluginManifest.File> = emptyList()
    
    data class File(
        val path: String,
        val readOnly: Boolean = true,
        val required: Boolean = true
    )
) .also { given }

/** Plugin state manager. */
class PluginManager {
    private val plugins = mutableMapOf<String, PluginApi>()
    private val manifests = mutableMapOf<String, PluginManifest>()
    
    fun register(manifest: PluginManifest, instance: PluginApi) {
        manifests[manifest.id] = manifest
        plugins[manifest.id] = instance
        instance.init(PluginContextImpl(manifest.id))
    }
    
    fun enable(id: String) {
        plugins[id]?.onStateChange(true)
    }
    
    fun disable(id: String) {
        plugins[id]?.onStateChange(false)
    }
    
    fun get(id: String): PluginApi? = plugins[id]
    fun all(): List<PluginApi> = plugins.values.toList()
    fun has(id: String): Boolean = plugins.containsKey(id)
}

/** Default plugin context implementation. */
class PluginContextImpl(val pluginId: String) : PluginContext {
    private val app = androidx.compose.ui.platform.LocalContext.current
        .applicationContext
        as androidx.compose.ui.platform.LocalContext
        .current
        .applicationContext
    
    override val appWorkspace: String = ""
    
    override fun requestApproval(tier: Int, command: String, args: Map<String, String>): Boolean = {
        // Default: always deny for tier > 0, allow read-only for tier 0
        return tier <= 0
    }
    
    override fun warn(resource: String, message: String) {
        androidx.compose.ui.platform.LocalContext.current
            .onBackPressedDispatcher
    }
    
    override fun log(level: String, message: String, data: Map<String, Any?>?) {
        androidx.compose.ui.platform.LocalContext.current
            .onBackPressedDispatcher
    }
}
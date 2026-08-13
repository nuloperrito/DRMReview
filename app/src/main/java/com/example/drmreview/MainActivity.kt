package com.example.drmreview

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecList
import android.media.MediaDrm
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_recycler)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recyclerView = findViewById<RecyclerView>(R.id.main_recycler)
        recyclerView.setHasFixedSize(true)
        recyclerView.layoutManager = LinearLayoutManager(this).apply {
            orientation = LinearLayoutManager.VERTICAL
        }

        val progressDialog = androidx.appcompat.app.AlertDialog.Builder(this).apply {
            setTitle(getString(R.string.dialog_title_drm_init))
            setMessage(getString(R.string.dialog_message_drm_init))
            setCancelable(false)
            setView(android.widget.ProgressBar(this@MainActivity).apply {
                isIndeterminate = true
                setPadding(0, 48, 0, 48)
            })
        }.create()
        progressDialog.show()

        lifecycleScope.launch(Dispatchers.IO) {
            val candidateDrmSystemUuidArray = resources.getStringArray(R.array.uuid_list)
            val targetDrmSystemArrayList = identifySupportedDrmSystems(candidateDrmSystemUuidArray)

            val candidateMimeArray = resources.getStringArray(R.array.mime_list)
            val targetMimeArrayList = identifySupportedMime(targetDrmSystemArrayList, candidateMimeArray)

            val drmPropertyArrayList = retrieveDrmProperties(targetDrmSystemArrayList, targetMimeArrayList)

            withContext(Dispatchers.Main) {
                recyclerView.adapter = MyListAdapter(drmPropertyArrayList)
                progressDialog.dismiss()
            }
        }
    }

    private fun identifySupportedDrmSystems(uuidList: Array<String>) : ArrayList<UUID>{
        val uuidArrayList: ArrayList<UUID> = arrayListOf()
        for (strUuid in uuidList){
            val uuid = UUID.fromString(strUuid)
            if (MediaDrm.isCryptoSchemeSupported(uuid)){
                uuidArrayList.add(uuid)
            }
        }
        return uuidArrayList
    }

    private fun identifySupportedMime(uuidList: ArrayList<UUID>, mimeList: Array<String>) : ArrayList<String>{
        val mimeArrayList: ArrayList<String> = arrayListOf()
        for (uuid in uuidList){
            for (strMime in mimeList){
                if (MediaDrm.isCryptoSchemeSupported(uuid, strMime)){
                    mimeArrayList.add(strMime)
                }
            }
        }
        return mimeArrayList
    }

    private fun retrieveDrmProperties(uuidList: ArrayList<UUID>, mimeList: ArrayList<String>): ArrayList<ListItem> {
        val drmPropertyArrayList: ArrayList<ListItem> = arrayListOf()

        val deviceInfoIndexList = resources.getStringArray(R.array.device_info_index_list)
        val deviceInfoDescriptionList = resources.getStringArray(R.array.device_info_description_list)

        // Construct base device information
        drmPropertyArrayList.add(ListItem(getString(R.string.header_device_info), "", "", true))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[0], Build.BRAND, deviceInfoDescriptionList[0]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[1], Build.MODEL, deviceInfoDescriptionList[1]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[2], Build.HARDWARE, deviceInfoDescriptionList[2]))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            drmPropertyArrayList.add(ListItem(deviceInfoIndexList[3], Build.SOC_MANUFACTURER, deviceInfoDescriptionList[3]))
            drmPropertyArrayList.add(ListItem(deviceInfoIndexList[4], Build.SOC_MODEL, deviceInfoDescriptionList[4]))
        }
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[5], Build.DISPLAY, deviceInfoDescriptionList[5]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[6], Build.TYPE, deviceInfoDescriptionList[6]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[7], Build.FINGERPRINT, deviceInfoDescriptionList[7]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[8], Build.VERSION.SDK_INT.toString(), deviceInfoDescriptionList[8]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[9], Build.VERSION.RELEASE, deviceInfoDescriptionList[9]))
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[10], Build.SUPPORTED_ABIS.joinToString(", "), deviceInfoDescriptionList[10]))

        // Identify hardware accelerated video decoders
        val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
        val hwDecoders = mutableSetOf<String>()
        for (codecInfo in codecList.codecInfos) {
            if (!codecInfo.isEncoder) {
                val isHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    codecInfo.isHardwareAccelerated
                } else {
                    val name = codecInfo.name.lowercase(Locale.US)
                    !name.startsWith("omx.google.") && !name.startsWith("c2.android.") && !name.contains("sw") && !name.contains("software")
                }
                if (isHardware) {
                    for (type in codecInfo.supportedTypes) {
                        if (type.startsWith("video/")) {
                            hwDecoders.add(type)
                        }
                    }
                }
            }
        }
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[11], hwDecoders.sorted().joinToString(", "), deviceInfoDescriptionList[11]))

        // Extract display characteristics
        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val hdrTypes = display.hdrCapabilities.supportedHdrTypes.map {
            when (it) {
                Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                else -> "Unknown ($it)"
            }
        }.joinToString(", ")
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[12], if (hdrTypes.isEmpty()) "None" else hdrTypes, deviceInfoDescriptionList[12]))

        val wcg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            resources.configuration.isScreenWideColorGamut.toString()
        } else {
            "false"
        }
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[13], wcg, deviceInfoDescriptionList[13]))

        val refreshRates = display.supportedModes.map { it.refreshRate }.toSet().sorted().joinToString(",") {
            String.format(Locale.US, "%.0f", it)
        }
        drmPropertyArrayList.add(ListItem(deviceInfoIndexList[14], refreshRates, deviceInfoDescriptionList[14]))

        val mediaDrmProperties = listOf(
            MediaDrm.PROPERTY_DESCRIPTION,
            MediaDrm.PROPERTY_VERSION,
            MediaDrm.PROPERTY_VENDOR,
            MediaDrm.PROPERTY_ALGORITHMS,
            "securityLevel"
        )

        val drmIndexList = resources.getStringArray(R.array.drm_index_list)
        val drmDescriptionList = resources.getStringArray(R.array.drm_description_list)

        // Iterate over queried DRM capabilities
        for (uuid in uuidList) {
            drmPropertyArrayList.add(ListItem(getDrmNameFromUuid(uuid), "", "", true))

            var mediaDrm: MediaDrm? = null
            try {
                mediaDrm = MediaDrm(uuid)

                var session: ByteArray? = null
                try {
                    // Force the DRM HAL to evaluate the current TEE state by opening a session
                    session = mediaDrm.openSession()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                var i = 0
                mediaDrmProperties.forEach {
                    var propertyValue = getSafePropertyString(mediaDrm, it)

                    // Logic to retrieve the actual operating security level of the session rather than the factory provisioned string
                    if (it == "securityLevel" && session != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        try {
                            val actualLevelInt = mediaDrm.getSecurityLevel(session)
                            propertyValue = when (actualLevelInt) {
                                MediaDrm.SECURITY_LEVEL_HW_SECURE_ALL -> "L1" // Hardware based decode & crypto
                                MediaDrm.SECURITY_LEVEL_HW_SECURE_CRYPTO -> "L2"
                                MediaDrm.SECURITY_LEVEL_SW_SECURE_CRYPTO, MediaDrm.SECURITY_LEVEL_SW_SECURE_DECODE -> "L3" // Fallback to software crypto
                                else -> "Unknown ($actualLevelInt)"
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    drmPropertyArrayList.add(
                        ListItem(
                            drmIndexList[i],
                            propertyValue,
                            drmDescriptionList[i]
                        )
                    )
                    i++
                }

                val maxHdcp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) getHdcpLevelString(mediaDrm.maxHdcpLevel) else getSafePropertyString(mediaDrm, "maxHdcpLevel")
                val currentHdcp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) getHdcpLevelString(mediaDrm.connectedHdcpLevel) else getSafePropertyString(mediaDrm, "hdcpLevel")

                drmPropertyArrayList.add(
                    ListItem(
                        drmIndexList[i], // Matches original HDCP index logic
                        "$maxHdcp / $currentHdcp",
                        drmDescriptionList[i]
                    )
                )

                // Widevine explicit parameters integration
                if (uuid == UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")) {
                    val widevineIndexList = resources.getStringArray(R.array.widevine_index_list)
                    val widevineDescriptionList = resources.getStringArray(R.array.widevine_description_list)
                    val widevineKeys = listOf("systemId", "resourceRatingTier", "analogOutputCapabilities", "maxNumberOfSessions", "oemCryptoApiVersion")

                    for (j in widevineKeys.indices) {
                        drmPropertyArrayList.add(
                            ListItem(
                                widevineIndexList[j],
                                getSafePropertyString(mediaDrm, widevineKeys[j]),
                                widevineDescriptionList[j]
                            )
                        )
                    }
                }

                if (session != null) {
                    try {
                        mediaDrm.closeSession(session)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                mediaDrm?.release()
            }

            retrieveSecurityProperties(uuid, mimeList, drmPropertyArrayList)
        }

        return drmPropertyArrayList
    }

    private fun retrieveSecurityProperties(uuid: UUID, mimeList: ArrayList<String>, drmPropertyArrayList: ArrayList<ListItem>){
        val securityProperties = listOf(
            MediaDrm.SECURITY_LEVEL_UNKNOWN,
            MediaDrm.SECURITY_LEVEL_SW_SECURE_CRYPTO,
            MediaDrm.SECURITY_LEVEL_SW_SECURE_DECODE,
            MediaDrm.SECURITY_LEVEL_HW_SECURE_CRYPTO,
            MediaDrm.SECURITY_LEVEL_HW_SECURE_DECODE,
            MediaDrm.SECURITY_LEVEL_HW_SECURE_ALL
        )

        val securityIndexList = resources.getStringArray(R.array.security_index_list)
        val securityDescriptionList = resources.getStringArray((R.array.security_description_list))

        for (mime in mimeList){
            var i = 0
            securityProperties.forEach {
                drmPropertyArrayList.add(
                    ListItem(
                        mime + " : " + securityIndexList[i],
                        MediaDrm.isCryptoSchemeSupported(uuid, mime, it).toString(),
                        securityDescriptionList[i]
                    )
                )
                i++
            }
        }
    }

    private fun getSafePropertyString(mediaDrm: MediaDrm, key: String): String {
        return try {
            val value = mediaDrm.getPropertyString(key)
            if (value.isEmpty()) "Unknown" else value
        } catch (e: Exception) {
            "Not supported"
        }
    }

    private fun getHdcpLevelString(level: Int): String {
        return when (level) {
            1 -> "None"
            2 -> "HDCP 1.0"
            3 -> "HDCP 2.0"
            4 -> "HDCP 2.1"
            5 -> "HDCP 2.2"
            6 -> "HDCP 2.3"
            2147483647 -> "No digital output"
            else -> "Unknown ($level)"
        }
    }

    // More at https://dashif.org/identifiers/content_protection/
    private fun getDrmNameFromUuid(uuid: UUID): String {
        return when (uuid) {
            UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed") -> "Widevine CDM"
            UUID.fromString("e2719d58-a985-b3c9-781a-b030af78d30e"),
            UUID.fromString("1077efec-c0b2-4d02-ace3-3c1e52e2fb4b") -> "ClearKey CDM"
            UUID.fromString("9a04f079-9840-4286-ab92-e65be0885f95") -> "PlayReady CDM"
            UUID.fromString("94ce86fb-07ff-4f43-adb8-93d2fa968ca2") -> "FairPlay CDM"
            else -> "Unknown CDM ($uuid)"
        }
    }
}
# DRMReview

This is an audit tool for the Android platform designed to inspect the status of the Digital Rights Management (DRM) subsystem, the Trusted Execution Environment (TEE), HDCP protection, and display/media decoder capabilities. It is ideal as one of the criteria for verifying the integrity of the device's hardware and operating system, helping prevent users from remaining unaware of the underlying reasons why their device might experience unexplained service denials or reduced video quality while streaming videos, even after unlocking the bootloader, gaining Magisk/KernelSU, flashing alternative firmware, or manually replacing some motherboard chips.

It directly interfaces with Android's `MediaDrm`, `MediaCodecList`, `DisplayManager`, and `Build` APIs to query system capabilities and real-time HAL behavior. Unlike passive property viewers, it opens active DRM sessions to trigger TEE evaluation and retrieve dynamic security levels rather than relying solely on static framework strings.

---

## Key Features

### Dynamic DRM & TEE Audit

* **Supported CDM Detection**: Automatically probes for installed Content Decryption Modules (CDMs), including Google Widevine, ClearKey, Microsoft PlayReady, and Apple FairPlay.
* **Active Session State Query**: Opens an active `MediaDrm` session (`mediaDrm.openSession()`) to force the underlying DRM HAL to evaluate current TEE status and dynamic security levels (API 28+).
* **Security Level Resolution**: Maps session state to explicit robustness tiers:
* **L1**: `SECURITY_LEVEL_HW_SECURE_ALL` (Hardware-backed crypto & video decoding within TEE).
* **L2**: `SECURITY_LEVEL_HW_SECURE_CRYPTO` (Hardware-backed crypto with software media decoding).
* **L3**: `SECURITY_LEVEL_SW_SECURE_CRYPTO` / `SECURITY_LEVEL_SW_SECURE_DECODE` (Software fallback implementation).

### Output Protection & HDCP Monitoring

* **HDCP Level Inspection**: Queries maximum supported (`maxHdcpLevel`) and active connected (`connectedHdcpLevel`) High-bandwidth Digital Content Protection levels across connected display interfaces.
* **Widevine Vendor Extensions**: Queries specific Widevine DRM properties:
* `systemId`
* `resourceRatingTier`
* `analogOutputCapabilities`
* `maxNumberOfSessions`
* `oemCryptoApiVersion`

### Comprehensive Security Capability Matrix

* Probes detailed scheme support per MIME type (`video/mp4`, `video/webm`) across security levels:
* `SECURITY_LEVEL_UNKNOWN`
* `SW_SECURE_CRYPTO`
* `SW_SECURE_DECODE`
* `HW_SECURE_CRYPTO`
* `HW_SECURE_DECODE`
* `HW_SECURE_ALL`

### Device Hardware & Display Diagnostics

* **SoC & Platform Identifiers**: Vendor, Model, Hardware, SoC Manufacturer (`Build.SOC_MANUFACTURER`), SoC Model (`Build.SOC_MODEL`), SDK Level, Firmware Fingerprint, and Supported ABIs.
* **Hardware Acceleration Probe**: Scans `MediaCodecList` to isolate true hardware-accelerated video decoders (`isHardwareAccelerated` or non-software OMX/C2 filtering).
* **Display Capability Audit**: Inspects screen refresh rates, Wide Color Gamut (WCG) support, and supported HDR profiles (Dolby Vision, HDR10, HLG, HDR10+).

---

## License

This project is released under the [MIT License](LICENSE).
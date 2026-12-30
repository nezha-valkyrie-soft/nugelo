package org.nezha.nugelo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.ContactsContract
import android.provider.MediaStore
import org.json.JSONObject
import java.io.File

/**
 * Wrapped native APIs callable from JS as nugelo._api(method, argsJson).
 * Returns a JSON string: { ok: true, ... } or { ok: false, error }.
 * Callback APIs (sensors, camera, gallery) use apiOn with a callback id.
 */
class NativeApi(
    private val host: HostBridge,
) {
    private val activity get() = host.activity
    private val sensors = SensorApi(host)
    private var pendingResultCallback = 0

    fun call(
        method: String,
        args: Props,
        callbackId: Int,
    ): String =
        try {
            when (method) {
                "vibrate" -> vibrate(args)
                "clipboard.set" -> clipboardSet(args)
                "clipboard.get" -> clipboardGet()
                "share" -> share(args)
                "storage.set" -> storageSet(args)
                "storage.get" -> storageGet(args)
                "storage.remove" -> storageRemove(args)
                "file.write" -> fileWrite(args)
                "file.read" -> fileRead(args)
                "file.list" -> fileList()
                "file.delete" -> fileDelete(args)
                "device.info" -> deviceInfo()
                "battery" -> battery()
                "network" -> network()
                "notification" -> notification(args)
                "permission.check" -> permissionCheck(args)
                "permission.request" -> permissionRequest(args)
                "location.last" -> locationLast()
                "camera" -> pickImage(callbackId, true)
                "gallery" -> pickImage(callbackId, false)
                "bluetooth" -> bluetooth()
                "nfc" -> nfc()
                "biometric" -> biometric()
                "contacts" -> contacts(args)
                "audio.beep" -> beep(args)
                "sensors.list" -> sensors.list()
                "sensors.on" -> sensors.on(args.string("sensor"), callbackId)
                "sensors.off" -> sensors.off(callbackId)
                "android.call" -> androidCall(args)
                "view.clear" -> viewClear(args)
                "widget.update" -> widgetUpdate(args)
                else -> error("unknown native api: $method")
            }
        } catch (e: Exception) {
            error(e.message ?: e.javaClass.simpleName)
        }

    private fun viewClear(args: Props): String {
        host.clearChildren(args.int("id"))
        return JSONObject().put("ok", true).toString()
    }

    private fun widgetUpdate(args: Props): String {
        NugeloWidget.update(
            activity,
            args.string("title", "Nugelo"),
            args.string("text"),
            args.string("button"),
        )
        return JSONObject().put("ok", true).toString()
    }

    /** MainActivity forwards camera/gallery results here. */
    fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        if (requestCode != REQUEST_PICK || pendingResultCallback == 0) return
        val uri = data?.data?.toString() ?: ""
        val payload =
            JSONObject()
                .put("ok", resultCode == android.app.Activity.RESULT_OK)
                .put("uri", uri)
        NugeloEngine.dispatch(pendingResultCallback, payload.toString())
        pendingResultCallback = 0
    }

    private fun vibrate(args: Props): String {
        val ms = args.int("ms", 200).toLong()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager =
                activity.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = activity.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
        return ok()
    }

    private fun clipboardSet(args: Props): String {
        val manager = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("nugelo", args.string("text")))
        return ok()
    }

    private fun clipboardGet(): String {
        val manager = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text =
            manager.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(activity)
                ?.toString() ?: ""
        return JSONObject().put("ok", true).put("text", text).toString()
    }

    private fun share(args: Props): String {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, args.string("title"))
                putExtra(Intent.EXTRA_TEXT, args.string("text"))
            }
        activity.startActivity(Intent.createChooser(intent, args.string("title", "Share")))
        return ok()
    }

    private fun prefs() = activity.getSharedPreferences("nugelo", Context.MODE_PRIVATE)

    private fun storageSet(args: Props): String {
        prefs().edit().putString(args.string("key"), args.string("value")).apply()
        return ok()
    }

    private fun storageGet(args: Props): String {
        val value = prefs().getString(args.string("key"), "") ?: ""
        return JSONObject().put("ok", true).put("value", value).toString()
    }

    private fun storageRemove(args: Props): String {
        prefs().edit().remove(args.string("key")).apply()
        return ok()
    }

    private fun safeFile(name: String): File = File(activity.filesDir, name.replace("/", "_").replace("..", "_"))

    private fun fileWrite(args: Props): String {
        safeFile(args.string("name")).writeText(args.string("text"))
        return ok()
    }

    private fun fileRead(args: Props): String {
        val file = safeFile(args.string("name"))
        if (!file.exists()) return error("file not found")
        return JSONObject().put("ok", true).put("text", file.readText()).toString()
    }

    private fun fileList(): String {
        val names = activity.filesDir.list()?.joinToString(",") ?: ""
        return JSONObject().put("ok", true).put("files", names).toString()
    }

    private fun fileDelete(args: Props): String {
        safeFile(args.string("name")).delete()
        return ok()
    }

    private fun deviceInfo(): String =
        JSONObject()
            .put("ok", true)
            .put("manufacturer", Build.MANUFACTURER)
            .put("model", Build.MODEL)
            .put("android", Build.VERSION.RELEASE)
            .put("sdk", Build.VERSION.SDK_INT)
            .put("abi", Build.SUPPORTED_ABIS.joinToString(","))
            .toString()

    private fun battery(): String {
        val intent =
            activity.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return JSONObject()
            .put("ok", true)
            .put("percent", if (scale > 0) level * 100 / scale else -1)
            .put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING)
            .toString()
    }

    private fun network(): String {
        val manager =
            activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork
        val caps = network?.let { manager.getNetworkCapabilities(it) }
        val type =
            when {
                caps == null -> "none"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
                else -> "other"
            }
        return JSONObject()
            .put("ok", true)
            .put("type", type)
            .put("online", caps != null)
            .toString()
    }

    private fun notification(args: Props): String {
        val manager =
            activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("nugelo", "Nugelo", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                android.app.Notification.Builder(activity, "nugelo")
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(activity)
            }
        val notification =
            builder
                .setContentTitle(args.string("title", "Nugelo"))
                .setContentText(args.string("text"))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)
                .build()
        manager.notify(args.int("id", 1), notification)
        return ok()
    }

    private fun permissionName(name: String): String =
        when (name.lowercase()) {
            "camera" -> Manifest.permission.CAMERA
            "location" -> Manifest.permission.ACCESS_FINE_LOCATION
            "contacts" -> Manifest.permission.READ_CONTACTS
            "microphone" -> Manifest.permission.RECORD_AUDIO
            "notifications" ->
                if (Build.VERSION.SDK_INT >= 33) {
                    Manifest.permission.POST_NOTIFICATIONS
                } else {
                    Manifest.permission.VIBRATE
                }
            "bluetooth" ->
                if (Build.VERSION.SDK_INT >= 31) {
                    Manifest.permission.BLUETOOTH_CONNECT
                } else {
                    Manifest.permission.BLUETOOTH
                }
            else -> name
        }

    private fun permissionCheck(args: Props): String {
        val granted =
            activity.checkSelfPermission(permissionName(args.string("name"))) ==
                PackageManager.PERMISSION_GRANTED
        return JSONObject().put("ok", true).put("granted", granted).toString()
    }

    private fun permissionRequest(args: Props): String {
        activity.requestPermissions(arrayOf(permissionName(args.string("name"))), 42)
        return ok()
    }

    private fun locationLast(): String {
        val manager = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (provider in providers) {
            try {
                @Suppress("MissingPermission")
                val location = manager.getLastKnownLocation(provider)
                if (location != null) {
                    return JSONObject()
                        .put("ok", true)
                        .put("latitude", location.latitude)
                        .put("longitude", location.longitude)
                        .put("accuracy", location.accuracy.toDouble())
                        .put("provider", provider)
                        .toString()
                }
            } catch (e: SecurityException) {
                return error("location permission not granted")
            }
        }
        return error("no last known location")
    }

    private fun pickImage(
        callbackId: Int,
        camera: Boolean,
    ): String {
        pendingResultCallback = callbackId
        val intent =
            if (camera) {
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            } else {
                Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            }
        @Suppress("DEPRECATION")
        activity.startActivityForResult(intent, REQUEST_PICK)
        return ok()
    }

    private fun bluetooth(): String {
        val manager = activity.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter: BluetoothAdapter? = manager.adapter
        return JSONObject()
            .put("ok", true)
            .put("available", adapter != null)
            .put("enabled", adapter?.isEnabled ?: false)
            .toString()
    }

    private fun nfc(): String {
        val adapter = NfcAdapter.getDefaultAdapter(activity)
        return JSONObject()
            .put("ok", true)
            .put("available", adapter != null)
            .put("enabled", adapter?.isEnabled ?: false)
            .toString()
    }

    private fun biometric(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return JSONObject().put("ok", true).put("available", false).toString()
        }
        val manager = activity.getSystemService(BiometricManager::class.java)
        val result = manager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return JSONObject()
            .put("ok", true)
            .put("available", result == BiometricManager.BIOMETRIC_SUCCESS)
            .put("code", result ?: -1)
            .toString()
    }

    private fun contacts(args: Props): String {
        val limit = args.int("limit", 20)
        val names = mutableListOf<String>()
        activity.contentResolver
            .query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val index = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                while (cursor.moveToNext() && names.size < limit) {
                    names.add(cursor.getString(index) ?: "")
                }
            }
        return JSONObject().put("ok", true).put("names", names.joinToString(",")).toString()
    }

    private fun beep(args: Props): String {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, args.int("ms", 200))
        return ok()
    }

    /**
     * Direct android.* access through reflection for static methods with
     * simple String/int/long/double/boolean arguments, e.g.
     * androidCall("android.os.Build", "getSerial", []) is not static-safe;
     * use wrapped APIs first, this is the escape hatch.
     */
    private fun androidCall(args: Props): String {
        val className = args.string("class")
        val methodName = args.string("method")
        val clazz = Class.forName(className)
        val method =
            clazz.methods.firstOrNull { it.name == methodName }
                ?: return error("method not found: $methodName")
        val result = method.invoke(null)
        return JSONObject().put("ok", true).put("result", result?.toString() ?: "").toString()
    }

    private fun ok(): String = JSONObject().put("ok", true).toString()

    private fun error(message: String): String = JSONObject().put("ok", false).put("error", message).toString()

    companion object {
        private const val REQUEST_PICK = 7001
    }
}

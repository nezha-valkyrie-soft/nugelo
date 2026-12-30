package org.nezha.nugelo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import org.json.JSONObject

/** All hardware sensors through one JS API: sensors.on("accelerometer", cb). */
class SensorApi(
    private val host: HostBridge,
) {
    private val manager =
        host.activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val listeners = mutableMapOf<Int, SensorEventListener>()

    fun list(): String {
        val names =
            manager.getSensorList(Sensor.TYPE_ALL).map { sensor ->
                JSONObject()
                    .put("name", sensor.name)
                    .put("type", sensor.type)
                    .put("vendor", sensor.vendor)
            }
        return JSONObject().put("ok", true).put("sensors", names.toString()).toString()
    }

    fun on(
        name: String,
        callbackId: Int,
    ): String {
        val type = sensorType(name) ?: return error("unknown sensor: $name")
        val sensor = manager.getDefaultSensor(type) ?: return error("sensor not available: $name")
        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val payload =
                        JSONObject()
                            .put("sensor", name)
                            .put("values", event.values.joinToString(","))
                            .put("timestamp", event.timestamp)
                    NugeloEngine.dispatch(callbackId, payload.toString())
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int,
                ) = Unit
            }
        listeners[callbackId] = listener
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        return JSONObject().put("ok", true).put("sensor", name).toString()
    }

    fun off(callbackId: Int): String {
        listeners.remove(callbackId)?.let { manager.unregisterListener(it) }
        return JSONObject().put("ok", true).toString()
    }

    private fun sensorType(name: String): Int? =
        when (name.lowercase()) {
            "accelerometer" -> Sensor.TYPE_ACCELEROMETER
            "gyroscope" -> Sensor.TYPE_GYROSCOPE
            "magnetometer", "magneticfield" -> Sensor.TYPE_MAGNETIC_FIELD
            "light" -> Sensor.TYPE_LIGHT
            "proximity" -> Sensor.TYPE_PROXIMITY
            "pressure" -> Sensor.TYPE_PRESSURE
            "gravity" -> Sensor.TYPE_GRAVITY
            "linearacceleration" -> Sensor.TYPE_LINEAR_ACCELERATION
            "rotationvector" -> Sensor.TYPE_ROTATION_VECTOR
            "stepcounter" -> Sensor.TYPE_STEP_COUNTER
            "heartrate" -> Sensor.TYPE_HEART_RATE
            "ambienttemperature" -> Sensor.TYPE_AMBIENT_TEMPERATURE
            "humidity" -> Sensor.TYPE_RELATIVE_HUMIDITY
            else -> null
        }

    private fun error(message: String): String =
        JSONObject().put("ok", false).put("error", message).toString()
}

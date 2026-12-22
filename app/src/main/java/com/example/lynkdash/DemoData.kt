package com.example.lynkdash

import org.json.JSONObject
import kotlin.random.Random

object DemoData {
    fun sample(): Flat = flatten(JSONObject("""
    {
      "vehicle_record": {
        "electricStatus": {"chargeLevel": ${95 + Random.nextInt(4)}, "distanceToEmptyOnBatteryOnly": 68, "timeToFullyCharged": 0},
        "fuel": {"level": 29.4, "distanceToEmpty": 330, "averageConsumption": 3.2},
        "odometer": {"odometerKm": 89164},
        "battery": {"chargeLevel": 88, "voltage": 13.4},
        "climate": {"preClimateActive": false, "interiorTemp": {"temp": 14}, "exteriorTemp": {"temp": 10}},
        "speed": {"speed": 0},
        "position": {"latitude": 37.98, "longitude": 23.72},
        "maintenanceStatus": {"daysToService": 579, "distanceToService": 22073, "engineHoursToService": 333,
          "engineCoolantTemperature": 26, "serviceWarningStatus": "NO_WARNING", "engineOilLevelStatus": "OK",
          "engineOilPressureStatus": "OK", "washerFluidLevelStatus": "OK"},
        "updatedAt": "2026-12-05T20:07:11Z"
      },
      "vehicle_shadow": {
        "evs": {"chargerStatusData": {"chargerConnectionStatus": "CHARGER_CONNECTION_DISCONNECTED", "chargerState": "CHARGER_STATE_IDLE"}},
        "vls": {"doorLocksStatus": "LOCKED", "trunkOpenStatus": "CLOSED", "engineHoodStatus": "CLOSED",
          "doorOpenStatusDriver": "CLOSED", "doorOpenStatusPassenger": "CLOSED",
          "doorOpenStatusDriverRear": "CLOSED", "doorOpenStatusPassengerRear": "CLOSED",
          "windowStatusDriver": "CLOSED", "windowStatusPassenger": "CLOSED",
          "windowStatusDriverRear": "CLOSED", "windowStatusPassengerRear": "CLOSED",
          "alarmStatusData": "NOT_ACTIVATED"},
        "bvs": {"engineStatus": "ENGINE_OFF"},
        "vrs": {"airbagStatus": {"srsStatus": "NOT_ACTIVATED"},
          "vehicleTyresStatus": {"driverFrontTyre": {"pressure": 2.4}, "passengerFrontTyre": {"pressure": 2.4},
            "driverRearTyre": {"pressure": 2.5}, "passengerRearTyre": {"pressure": 2.5}}},
        "vms": {"bulbStatus": {"lowBeamAny": "OK", "highBeamAny": "OK", "stopAny": "OK", "positionAny": "OK",
          "leftTurnAny": "OK", "rightTurnAny": "OK"}}
      },
      "vehicle_address": "Αθήνα, Ελλάδα"
    }
    """.trimIndent()))
}

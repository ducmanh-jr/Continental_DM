package com.dayspace.app.data.storage

import android.content.Context
import androidx.core.content.edit
import com.dayspace.app.domain.model.MoodCheckInEntry
import com.dayspace.app.domain.model.MoodQuadrant
import com.dayspace.app.domain.model.MysteryChestReward
import com.dayspace.app.domain.model.MysteryRewardType
import com.dayspace.app.domain.model.SanctuaryBloom
import com.dayspace.app.domain.model.SanctuarySpecies
import com.dayspace.app.domain.model.TimeCapsuleEntry
import com.dayspace.app.domain.model.UlyssesPact
import com.dayspace.app.domain.model.UlyssesPactStatus
import com.dayspace.app.domain.model.UlyssesPactType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ApexUserState(
    val bonusXp: Int = 0,
    val bonusShields: Int = 0,
    val claimedChestDates: Set<String> = emptySet(),
    val lastChestReward: MysteryChestReward? = null,
    val timeCapsules: List<TimeCapsuleEntry> = emptyList(),
    val sanctuaryBlooms: List<SanctuaryBloom> = emptyList(),
    val morningEnergyByDate: Map<String, Int> = emptyMap(),
    val ulyssesPacts: List<UlyssesPact> = emptyList(),
    val moodLogs: List<MoodCheckInEntry> = emptyList(),
    val phoenixRecoveredDates: Set<String> = emptySet(),
    val activeTemptationReward: String = ""
)

data class WidgetSnapshotData(
    val progressPercent: Int = 15,
    val topStreak: Int = 0,
    val moodLabelVi: String = "Go · Sẵn sàng",
    val moodLabelEn: String = "Go · Ready",
    val topTasks: List<String> = emptyList(),
    val nextCapsuleDays: Int? = null,
    val isEnglish: Boolean = false
)

object ApexBehavioralStorage {
    private const val FILE_NAME = "apex_behavioral_v1.json"
    private const val WIDGET_PREFS = "dayspace_widget_snapshot"
    private val ioLock = Any()

    fun load(context: Context): ApexUserState = synchronized(ioLock) {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return ApexUserState()
        return runCatching {
            fromJsonObject(JSONObject(file.readText(Charsets.UTF_8)))
        }.getOrElse { ApexUserState() }
    }

    fun fromJsonObject(json: JSONObject): ApexUserState {
        val claimed = mutableSetOf<String>()
        val claimedArr = json.optJSONArray("claimedChestDates") ?: JSONArray()
        for (i in 0 until claimedArr.length()) {
            claimedArr.optString(i).takeIf { it.isNotBlank() }?.let(claimed::add)
        }

        val lastRewardObj = json.optJSONObject("lastChestReward")
        val lastReward = lastRewardObj?.let { obj ->
            val type = runCatching {
                MysteryRewardType.valueOf(obj.optString("type", MysteryRewardType.DOUBLE_XP.name))
            }.getOrDefault(MysteryRewardType.DOUBLE_XP)
            MysteryChestReward(
                dateKey = obj.optString("dateKey", ""),
                type = type,
                titleVi = obj.optString("titleVi", ""),
                titleEn = obj.optString("titleEn", ""),
                detailVi = obj.optString("detailVi", ""),
                detailEn = obj.optString("detailEn", ""),
                xpBonus = obj.optInt("xpBonus", 0)
            )
        }

        val capsules = mutableListOf<TimeCapsuleEntry>()
        val capArr = json.optJSONArray("timeCapsules") ?: JSONArray()
        for (i in 0 until capArr.length()) {
            val obj = capArr.optJSONObject(i) ?: continue
            capsules += TimeCapsuleEntry(
                id = obj.optString("id", "cap_$i"),
                title = obj.optString("title", ""),
                message = obj.optString("message", ""),
                createdAtMillis = obj.optLong("createdAtMillis", 0L),
                unlockAtMillis = obj.optLong("unlockAtMillis", 0L),
                openedAtMillis = if (obj.has("openedAtMillis") && !obj.isNull("openedAtMillis")) {
                    obj.optLong("openedAtMillis")
                } else null,
                reflectionReply = obj.optString("reflectionReply", "")
            )
        }

        val blooms = mutableListOf<SanctuaryBloom>()
        val bloomArr = json.optJSONArray("sanctuaryBlooms") ?: JSONArray()
        for (i in 0 until bloomArr.length()) {
            val obj = bloomArr.optJSONObject(i) ?: continue
            val species = runCatching {
                SanctuarySpecies.valueOf(obj.optString("species", SanctuarySpecies.LOTUS_LAMP.name))
            }.getOrDefault(SanctuarySpecies.LOTUS_LAMP)
            blooms += SanctuaryBloom(
                id = obj.optString("id", "bloom_$i"),
                dateKey = obj.optString("dateKey", ""),
                title = obj.optString("title", ""),
                minutes = obj.optInt("minutes", 10),
                species = species,
                completed = obj.optBoolean("completed", true),
                createdAtMillis = obj.optLong("createdAtMillis", 0L)
            )
        }

        val morningEnergy = mutableMapOf<String, Int>()
        val energyObj = json.optJSONObject("morningEnergyByDate")
        if (energyObj != null) {
            energyObj.keys().forEach { k ->
                morningEnergy[k] = energyObj.optInt(k, 0).coerceIn(-1, 1)
            }
        }

        val pacts = mutableListOf<UlyssesPact>()
        val pactArr = json.optJSONArray("ulyssesPacts") ?: JSONArray()
        for (i in 0 until pactArr.length()) {
            val obj = pactArr.optJSONObject(i) ?: continue
            val type = runCatching {
                UlyssesPactType.valueOf(obj.optString("type", UlyssesPactType.STREAK_3D.name))
            }.getOrDefault(UlyssesPactType.STREAK_3D)
            val status = runCatching {
                UlyssesPactStatus.valueOf(obj.optString("status", UlyssesPactStatus.ACTIVE.name))
            }.getOrDefault(UlyssesPactStatus.ACTIVE)
            pacts += UlyssesPact(
                id = obj.optString("id", "pact_$i"),
                type = type,
                stakeXp = obj.optInt("stakeXp", 50),
                rewardXp = obj.optInt("rewardXp", 100),
                startDateKey = obj.optString("startDateKey", ""),
                endDateKey = obj.optString("endDateKey", ""),
                status = status
            )
        }

        val moods = mutableListOf<MoodCheckInEntry>()
        val moodArr = json.optJSONArray("moodLogs") ?: JSONArray()
        for (i in 0 until moodArr.length()) {
            val obj = moodArr.optJSONObject(i) ?: continue
            val quadrant = runCatching {
                MoodQuadrant.valueOf(obj.optString("quadrant", MoodQuadrant.LOW_PLEASANT.name))
            }.getOrDefault(MoodQuadrant.LOW_PLEASANT)
            moods += MoodCheckInEntry(
                id = obj.optString("id", "mood_$i"),
                dateKey = obj.optString("dateKey", ""),
                emotionId = obj.optString("emotionId", "calm"),
                quadrant = quadrant,
                timestampMillis = obj.optLong("timestampMillis", 0L)
            )
        }

        val phoenixDates = mutableSetOf<String>()
        val phoenixArr = json.optJSONArray("phoenixRecoveredDates") ?: JSONArray()
        for (i in 0 until phoenixArr.length()) {
            phoenixArr.optString(i).takeIf { it.isNotBlank() }?.let(phoenixDates::add)
        }

        return ApexUserState(
            bonusXp = json.optInt("bonusXp", 0).coerceAtLeast(0),
            bonusShields = json.optInt("bonusShields", 0).coerceAtLeast(0),
            claimedChestDates = claimed,
            lastChestReward = lastReward,
            timeCapsules = capsules,
            sanctuaryBlooms = blooms,
            morningEnergyByDate = morningEnergy,
            ulyssesPacts = pacts,
            moodLogs = moods,
            phoenixRecoveredDates = phoenixDates,
            activeTemptationReward = json.optString("activeTemptationReward", "")
        )
    }

    fun toJsonObject(state: ApexUserState): JSONObject = JSONObject().apply {
        put("bonusXp", state.bonusXp)
        put("bonusShields", state.bonusShields)
        put("claimedChestDates", JSONArray(state.claimedChestDates.toList().takeLast(60)))
        state.lastChestReward?.let { reward ->
            put(
                "lastChestReward",
                JSONObject().apply {
                    put("dateKey", reward.dateKey)
                    put("type", reward.type.name)
                    put("titleVi", reward.titleVi)
                    put("titleEn", reward.titleEn)
                    put("detailVi", reward.detailVi)
                    put("detailEn", reward.detailEn)
                    put("xpBonus", reward.xpBonus)
                }
            )
        }
        put(
            "timeCapsules",
            JSONArray().apply {
                state.timeCapsules.forEach { cap ->
                    put(
                        JSONObject().apply {
                            put("id", cap.id)
                            put("title", cap.title)
                            put("message", cap.message)
                            put("createdAtMillis", cap.createdAtMillis)
                            put("unlockAtMillis", cap.unlockAtMillis)
                            if (cap.openedAtMillis != null) put("openedAtMillis", cap.openedAtMillis)
                            put("reflectionReply", cap.reflectionReply)
                        }
                    )
                }
            }
        )
        put(
            "sanctuaryBlooms",
            JSONArray().apply {
                state.sanctuaryBlooms.takeLast(180).forEach { bloom ->
                    put(
                        JSONObject().apply {
                            put("id", bloom.id)
                            put("dateKey", bloom.dateKey)
                            put("title", bloom.title)
                            put("minutes", bloom.minutes)
                            put("species", bloom.species.name)
                            put("completed", bloom.completed)
                            put("createdAtMillis", bloom.createdAtMillis)
                        }
                    )
                }
            }
        )
        put(
            "morningEnergyByDate",
            JSONObject().apply {
                state.morningEnergyByDate.entries.toList().takeLast(30).forEach { (k, v) ->
                    put(k, v)
                }
            }
        )
        put(
            "ulyssesPacts",
            JSONArray().apply {
                state.ulyssesPacts.takeLast(40).forEach { pact ->
                    put(
                        JSONObject().apply {
                            put("id", pact.id)
                            put("type", pact.type.name)
                            put("stakeXp", pact.stakeXp)
                            put("rewardXp", pact.rewardXp)
                            put("startDateKey", pact.startDateKey)
                            put("endDateKey", pact.endDateKey)
                            put("status", pact.status.name)
                        }
                    )
                }
            }
        )
        put(
            "moodLogs",
            JSONArray().apply {
                state.moodLogs.takeLast(120).forEach { entry ->
                    put(
                        JSONObject().apply {
                            put("id", entry.id)
                            put("dateKey", entry.dateKey)
                            put("emotionId", entry.emotionId)
                            put("quadrant", entry.quadrant.name)
                            put("timestampMillis", entry.timestampMillis)
                        }
                    )
                }
            }
        )
        put("phoenixRecoveredDates", JSONArray(state.phoenixRecoveredDates.toList().takeLast(30)))
        put("activeTemptationReward", state.activeTemptationReward)
    }

    fun save(context: Context, state: ApexUserState) {
        synchronized(ioLock) {
            runCatching {
                val root = toJsonObject(state)
                val file = File(context.filesDir, FILE_NAME)
                val tmp = File(context.filesDir, "$FILE_NAME.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            }
        }
    }

    fun clear(context: Context) {
        synchronized(ioLock) {
            runCatching {
                File(context.filesDir, FILE_NAME).delete()
                File(context.filesDir, "$FILE_NAME.tmp").delete()
                context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit { clear() }
            }
        }
    }

    fun saveWidgetSnapshot(context: Context, snapshot: WidgetSnapshotData) {
        runCatching {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            prefs.edit {
                putInt("progressPercent", snapshot.progressPercent)
                putInt("topStreak", snapshot.topStreak)
                putString("moodLabelVi", snapshot.moodLabelVi)
                putString("moodLabelEn", snapshot.moodLabelEn)
                putString("topTasksJson", JSONArray(snapshot.topTasks.take(3)).toString())
                if (snapshot.nextCapsuleDays != null) {
                    putInt("nextCapsuleDays", snapshot.nextCapsuleDays)
                } else {
                    remove("nextCapsuleDays")
                }
                putBoolean("isEnglish", snapshot.isEnglish)
            }
        }
    }

    fun loadWidgetSnapshot(context: Context): WidgetSnapshotData {
        return runCatching {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val arr = JSONArray(prefs.getString("topTasksJson", "[]") ?: "[]")
            val tasks = buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            WidgetSnapshotData(
                progressPercent = prefs.getInt("progressPercent", 15).coerceIn(0, 100),
                topStreak = prefs.getInt("topStreak", 0).coerceAtLeast(0),
                moodLabelVi = prefs.getString("moodLabelVi", "Go · Sẵn sàng") ?: "Go · Sẵn sàng",
                moodLabelEn = prefs.getString("moodLabelEn", "Go · Ready") ?: "Go · Ready",
                topTasks = tasks,
                nextCapsuleDays = if (prefs.contains("nextCapsuleDays")) prefs.getInt("nextCapsuleDays", 0) else null,
                isEnglish = prefs.getBoolean("isEnglish", false)
            )
        }.getOrElse { WidgetSnapshotData() }
    }
}

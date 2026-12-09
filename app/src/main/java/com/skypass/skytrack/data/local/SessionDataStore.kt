package com.skypass.skytrack.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "skytrack_session")

@Singleton
class SessionDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val token = stringPreferencesKey("session_token")
        val employeeId = stringPreferencesKey("employee_id")
        val employeeName = stringPreferencesKey("employee_name")
        val employeeRole = stringPreferencesKey("employee_role")
        val managerName = stringPreferencesKey("manager_name")
        val departmentName = stringPreferencesKey("department_name")
        val workShiftName = stringPreferencesKey("work_shift_name")
        val attendancePercent = stringPreferencesKey("attendance_percent")
        val leaveQuota = stringPreferencesKey("leave_quota")
        val ytdOvertime = stringPreferencesKey("ytd_overtime")
        val createdAt = stringPreferencesKey("created_at")
        val joiningDate = stringPreferencesKey("joining_date")
        val profilePhotoUrl = stringPreferencesKey("profile_photo_url")

        val rememberMe = booleanPreferencesKey("remember_me")
        val savedEmployeeId = stringPreferencesKey("saved_employee_id")
        val savedPassword = stringPreferencesKey("saved_password")
        /** Remember me: the password, encrypted with a Keystore key (see RememberedPasswordCipher) */
        val rememberedPasswordCt = stringPreferencesKey("remembered_password_ct")
        val rememberedPasswordIv = stringPreferencesKey("remembered_password_iv")
    }

    val session: Flow<Session?> = context.sessionDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val token = prefs[Keys.token]
            if (token.isNullOrBlank()) {
                null
            } else {
                Session(
                    token = token,
                    employeeId = prefs[Keys.employeeId].orEmpty(),
                    name = prefs[Keys.employeeName].orEmpty(),
                    role = prefs[Keys.employeeRole].orEmpty(),
                    managerName = prefs[Keys.managerName].orEmpty(),
                    departmentName = prefs[Keys.departmentName].orEmpty(),
                    workShiftName = prefs[Keys.workShiftName].orEmpty(),
                    attendancePercent = prefs[Keys.attendancePercent].orEmpty(),
                    leaveQuota = prefs[Keys.leaveQuota].orEmpty(),
                    ytdOvertime = prefs[Keys.ytdOvertime].orEmpty(),
                    createdAt = prefs[Keys.createdAt].orEmpty(),
                    joiningDate = prefs[Keys.joiningDate].orEmpty(),
                    profilePhotoUrl = prefs[Keys.profilePhotoUrl].orEmpty()
                )
            }
        }

    val rememberedAccount: Flow<RememberedAccount> = context.sessionDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val remember = prefs[Keys.rememberMe] ?: false
            val ct = prefs[Keys.rememberedPasswordCt]
            val iv = prefs[Keys.rememberedPasswordIv]
            RememberedAccount(
                employeeId = if (remember) prefs[Keys.savedEmployeeId].orEmpty() else "",
                password = if (remember && ct != null && iv != null) RememberedPasswordCipher.decrypt(ct, iv).orEmpty() else "",
                rememberMe = remember
            )
        }

    suspend fun saveSession(session: Session) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.token] = session.token
            prefs[Keys.employeeId] = session.employeeId
            prefs[Keys.employeeName] = session.name
            prefs[Keys.employeeRole] = session.role
            prefs[Keys.managerName] = session.managerName
            prefs[Keys.departmentName] = session.departmentName
            prefs[Keys.workShiftName] = session.workShiftName
            prefs[Keys.attendancePercent] = session.attendancePercent
            prefs[Keys.leaveQuota] = session.leaveQuota
            prefs[Keys.ytdOvertime] = session.ytdOvertime
            prefs[Keys.createdAt] = session.createdAt
            prefs[Keys.joiningDate] = session.joiningDate
            prefs[Keys.profilePhotoUrl] = session.profilePhotoUrl
        }
    }

    suspend fun updateProfilePhoto(photoUrl: String) {
        context.sessionDataStore.edit { prefs ->
            if (photoUrl.isBlank()) {
                prefs.remove(Keys.profilePhotoUrl)
            } else {
                prefs[Keys.profilePhotoUrl] = photoUrl
            }
        }
    }

    /**
     * Remember me fills in the employee ID and password on the sign-in screen (the employee still taps
     * Sign in). The password is stored only in encrypted form; turning Remember me off erases both.
     */
    suspend fun saveRememberMe(remember: Boolean, employeeId: String, password: String = "") {
        val encrypted = if (remember && password.isNotEmpty()) runCatching { RememberedPasswordCipher.encrypt(password) }.getOrNull() else null
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.rememberMe] = remember
            if (remember) {
                prefs[Keys.savedEmployeeId] = employeeId.trim()
            } else {
                prefs.remove(Keys.savedEmployeeId)
            }
            if (encrypted != null) {
                prefs[Keys.rememberedPasswordCt] = encrypted.first
                prefs[Keys.rememberedPasswordIv] = encrypted.second
            } else {
                prefs.remove(Keys.rememberedPasswordCt)
                prefs.remove(Keys.rememberedPasswordIv)
            }
            // Old plain-text slot from earlier versions: never used
            prefs.remove(Keys.savedPassword)
        }
    }

    /** After a password change: keep the remembered password current (only if Remember me is on) */
    suspend fun updateRememberedPassword(employeeId: String, password: String) {
        val prefs = context.sessionDataStore.data.first()
        if (prefs[Keys.rememberMe] == true && prefs[Keys.savedEmployeeId].equals(employeeId.trim(), ignoreCase = true)) {
            saveRememberMe(true, employeeId, password)
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.token)
            prefs.remove(Keys.employeeId)
            prefs.remove(Keys.employeeName)
            prefs.remove(Keys.employeeRole)
            prefs.remove(Keys.managerName)
            prefs.remove(Keys.departmentName)
            prefs.remove(Keys.workShiftName)
            prefs.remove(Keys.attendancePercent)
            prefs.remove(Keys.leaveQuota)
            prefs.remove(Keys.ytdOvertime)
            prefs.remove(Keys.profilePhotoUrl)
            prefs.remove(Keys.savedPassword)
        }
    }

    suspend fun clear() {
        clearSession()
    }
}

data class RememberedAccount(
    val employeeId: String = "",
    val password: String = "",
    val rememberMe: Boolean = false
)

data class Session(
    val token: String,
    val employeeId: String,
    val name: String,
    val role: String,
    val managerName: String = "",
    val departmentName: String = "",
    val workShiftName: String = "",
    val attendancePercent: String = "",
    val leaveQuota: String = "",
    val ytdOvertime: String = "",
    val createdAt: String = "",
    val joiningDate: String = "",
    val profilePhotoUrl: String = ""
)

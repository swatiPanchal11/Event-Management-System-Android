package com.netratechnosys.adminhive

import android.content.Context
import android.content.SharedPreferences
import android.view.LayoutInflater
import android.widget.TextView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.netratechnosys.adminhive.Model.User

class Const(private val mContext: Context) {

    fun getShared(): SharedPreferences {
        return mContext.getSharedPreferences(mContext.getString(R.string.app_name), Context.MODE_PRIVATE)
    }

    fun ShowDialog(alertMessage: String) {
        val dialogView = LayoutInflater.from(mContext).inflate(R.layout.custom_alert_dialog, null)

        val errorMessage = dialogView.findViewById<TextView>(R.id.errorMessage)
        val btnOk = dialogView.findViewById<TextView>(R.id.btnOk)

        errorMessage.text = alertMessage

        val dialog = android.app.AlertDialog.Builder(mContext)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)


        btnOk.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    fun ShowDialog2(alertMessage: String, onConfirm: () -> Unit) {
        val dialogView = LayoutInflater.from(mContext).inflate(R.layout.custom_alert_dialog2, null)

        val errorMessage = dialogView.findViewById<TextView>(R.id.errorMessage)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val btnDelete = dialogView.findViewById<TextView>(R.id.btnDelete)

        errorMessage.text = alertMessage

        val dialog = android.app.AlertDialog.Builder(mContext)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Cancel dismisses dialog
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        // Delete triggers onConfirm
        btnDelete.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }

        dialog.show()
    }


    private val prefs = mContext.getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)


    fun setToken(token: String) {
        prefs.edit().putString("token", token).apply()
    }

    fun getToken(): String? {
        return prefs.getString("token", null)
    }

    fun SetProgress(`is`: Boolean) {
        if (`is`) {
            WaitingDialog.show(mContext)
        } else {
            WaitingDialog.dismiss()
        }
    }

    fun getUser(): User? {
        val json = getShared().getString("login", "") ?: ""
        return if (json.isEmpty()) {
            null
        } else {
            val type = object : TypeToken<User>() {}.type
            Gson().fromJson<User>(json, type)
        }
    }

    fun setUser(data: User?) {
        if (data != null) {
            val json = Gson().toJson(data)
            getShared().edit().putString("login", json).apply()
        }
    }
}
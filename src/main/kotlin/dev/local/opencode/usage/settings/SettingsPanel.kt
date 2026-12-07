package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.ui.JBIntSpinner
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPasswordField
import com.intellij.util.ui.FormBuilder
import dev.local.opencode.usage.api.ApiResult
import java.awt.event.ActionListener
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

class SettingsPanel(
    private val controller: SettingsController,
    private var model: SettingsModel
) {
    private val tokenField = JBPasswordField()
    private val intervalSpinner = JBIntSpinner(
        model.intervalMinutes,
        OpenCodeSettings.MIN_INTERVAL,
        OpenCodeSettings.MAX_INTERVAL
    )
    private val statusLabel = JBLabel()
    private val checkButton = JButton("Check token")

    val component: JComponent = FormBuilder.createFormBuilder()
        .addLabeledComponent("Token:", tokenField)
        .addLabeledComponent("Refresh interval (minutes):", intervalSpinner)
        .addComponent(checkButton)
        .addComponent(statusLabel)
        .addComponentFillVertically(JPanel(), 0)
        .panel

    init {
        tokenField.text = model.token ?: ""
        checkButton.addActionListener(checkTokenListener())
    }

    fun isModified(): Boolean =
        String(tokenField.password) != (model.token ?: "") ||
            intervalSpinner.number != model.intervalMinutes

    fun apply(): Result<Unit> =
        controller.apply(String(tokenField.password), intervalSpinner.number)
            .onFailure { statusLabel.text = it.message ?: "Settings error" }

    fun reset(newModel: SettingsModel) {
        model = newModel
        tokenField.text = newModel.token ?: ""
        intervalSpinner.number = newModel.intervalMinutes
        statusLabel.text = ""
    }

    private fun checkTokenListener() = ActionListener {
        val token = String(tokenField.password)
        if (token.isBlank()) {
            statusLabel.text = "Token is empty"
            return@ActionListener
        }
        checkButton.isEnabled = false
        ApplicationManager.getApplication().executeOnPooledThread {
            val result = controller.checkToken(token)
            ApplicationManager.getApplication().invokeLater {
                checkButton.isEnabled = true
                statusLabel.text = when (result) {
                    is ApiResult.Success -> "Token is valid"
                    is ApiResult.Failure -> result.error.message
                }
            }
        }
    }
}

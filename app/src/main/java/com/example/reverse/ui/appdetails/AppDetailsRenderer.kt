package com.example.reverse.ui.appdetails

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.reverse.R
import com.example.reverse.data.model.AppDetailsData
import com.example.reverse.data.model.AppPermissionInfo
import com.example.reverse.databinding.ActivityAppDetailsBinding
import com.google.android.material.card.MaterialCardView

class AppDetailsRenderer(
    private val context: Context,
    private val binding: ActivityAppDetailsBinding
) {

    // отображает сведения о приложении на экране
    fun render(
        details: AppDetailsData,
        packageName: String,
        mode: String,
        onPrepareRequest: (String) -> Unit
    ) {

        binding.detailAppIcon.setImageDrawable(details.icon)
        binding.detailAppName.text = details.appName
        binding.detailAppVersion.text = "Версия ${details.version}"
        binding.detailPackage.text = packageName

        setupMode(mode)
        showPermissions(details.permissions)

        updateStatistics(
            details.permissions.size,
            details.grantedCount
        )

        val score = details.score

        if (score != null) {
            updatePrivacyScore(
                score,
                details.riskText,
                details.description
            )

            showRecommendations(details.recommendations)
        }

        if (mode == "cleaner") {
            setupCleaner(details.appName, onPrepareRequest)
        }
    }

    // показывает ошибку загрузки данных
    fun showLoadingError() {

        binding.screenTitle.text = "Ошибка загрузки"

        binding.screenSubtitle.text =
            "Не удалось получить информацию об этом приложении"

        binding.detailAppName.text = "Приложение недоступно"

        binding.privacySection.visibility = View.GONE
        binding.permissionsSection.visibility = View.GONE
        binding.cleanerSection.visibility = View.GONE
    }

    // настраивает экран в соответствии с режимом проверки
    private fun setupMode(mode: String) {

        when (mode) {
            "privacy" -> {
                binding.screenTitle.text = "Privacy Check"
                binding.screenSubtitle.text =
                    "Анализ конфиденциальности приложения"

                binding.privacySection.visibility = View.VISIBLE
                binding.permissionsSection.visibility = View.GONE
                binding.cleanerSection.visibility = View.GONE
            }

            "permissions" -> {
                binding.screenTitle.text = "Permission Check"
                binding.screenSubtitle.text =
                    "Подробная информация о доступах приложения"

                binding.privacySection.visibility = View.GONE
                binding.permissionsSection.visibility = View.VISIBLE
                binding.cleanerSection.visibility = View.GONE
            }

            "cleaner" -> {
                binding.screenTitle.text = "Data Cleaner"
                binding.screenSubtitle.text =
                    "Подготовка запроса на удаление персональных данных"

                binding.privacySection.visibility = View.GONE
                binding.permissionsSection.visibility = View.GONE
                binding.cleanerSection.visibility = View.VISIBLE
            }

            else -> {
                binding.screenTitle.text = "Информация о приложении"
                binding.screenSubtitle.text =
                    "Сведения об установленном приложении"

                binding.privacySection.visibility = View.VISIBLE
                binding.permissionsSection.visibility = View.VISIBLE
                binding.cleanerSection.visibility = View.GONE
            }
        }
    }

    // обновляет статистику разрешений
    private fun updateStatistics(
        permissionsCount: Int,
        grantedCount: Int
    ) {
        binding.permissionsCount.text = permissionsCount.toString()
        binding.grantedCount.text = grantedCount.toString()
    }

    // отображает список разрешений приложения
    private fun showPermissions(
        permissions: List<AppPermissionInfo>
    ) {

        binding.permissionsContainer.removeAllViews()

        if (permissions.isEmpty()) {
            binding.noPermissions.visibility = View.VISIBLE
            binding.noPermissions.text =
                "Приложение не объявило запрашиваемые разрешения."
            return
        }

        binding.noPermissions.visibility = View.GONE

        for (permission in permissions) {

            val card = MaterialCardView(context)

            card.radius = dp(16).toFloat()
            card.cardElevation = 0f

            card.setCardBackgroundColor(
                context.getColor(R.color.surface)
            )

            card.strokeWidth = dp(1)
            card.strokeColor = context.getColor(R.color.background)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            params.bottomMargin = dp(10)
            card.layoutParams = params

            val content = LinearLayout(context)

            content.orientation = LinearLayout.VERTICAL

            content.setPadding(
                dp(15),
                dp(13),
                dp(15),
                dp(13)
            )

            val name = TextView(context)

            name.text = permission.name
            name.textSize = 14f
            name.setTextColor(context.getColor(R.color.white))

            val details = TextView(context)

            details.text = permission.shortName
            details.textSize = 10f
            details.setTextColor(
                context.getColor(R.color.text_secondary)
            )
            details.setPadding(0, dp(4), 0, 0)

            val status = TextView(context)

            status.text = if (permission.isGranted) {
                "●  Предоставлено"
            } else {
                "○  Не предоставлено"
            }

            status.textSize = 12f

            status.setTextColor(
                if (permission.isGranted) {
                    context.getColor(R.color.green)
                } else {
                    context.getColor(R.color.text_secondary)
                }
            )

            status.setPadding(0, dp(9), 0, 0)

            val type = TextView(context)

            type.text = if (permission.isDangerous) {
                "Чувствительное разрешение"
            } else {
                "Обычное разрешение"
            }

            type.textSize = 10f

            type.setTextColor(
                if (permission.isDangerous) {
                    context.getColor(R.color.purple_light)
                } else {
                    context.getColor(R.color.text_secondary)
                }
            )

            type.setPadding(0, dp(5), 0, 0)

            content.addView(name)
            content.addView(details)
            content.addView(status)
            content.addView(type)

            card.addView(content)

            binding.permissionsContainer.addView(card)
        }
    }

    // обновляет блок оценки приватности
    private fun updatePrivacyScore(
        score: Int,
        riskText: String,
        description: String
    ) {

        binding.detailScore.text = score.toString()
        binding.detailRisk.text = riskText

        binding.detailRisk.setTextColor(
            when {
                score >= 80 -> context.getColor(R.color.green)
                score >= 60 -> Color.rgb(255, 193, 7)
                else -> Color.rgb(244, 67, 54)
            }
        )

        binding.scoreProgress.progress = score

        binding.scoreProgress.setIndicatorColor(
            context.getColor(R.color.green)
        )

        binding.detailScoreDescription.text = description
    }

    // отображает рекомендации пользователю
    private fun showRecommendations(
        recommendations: List<String>
    ) {

        binding.recommendationsContainer.removeAllViews()

        for (recommendation in recommendations) {
            addInformationCard(
                binding.recommendationsContainer,
                "Рекомендация",
                recommendation
            )
        }
    }

    // настраивает блок очистки или дополнительных действий
    private fun setupCleaner(
        appName: String,
        onPrepareRequest: (String) -> Unit
    ) {

        binding.cleanerDescription.text =
            "REVERSE поможет подготовить обращение в $appName с просьбой удалить персональные данные. Приложение не удаляет данные самостоятельно: заявление необходимо отправить через официальный канал сервиса."

        binding.prepareRequestButton.setOnClickListener {
            onPrepareRequest(appName)
        }
    }

    // добавляет информационную карточку на экран
    private fun addInformationCard(
        container: LinearLayout,
        title: String,
        description: String
    ) {

        val card = MaterialCardView(context).apply {

            radius = dp(14).toFloat()
            cardElevation = 0f

            setCardBackgroundColor(
                context.getColor(R.color.recommendation_background)
            )

            strokeWidth = dp(1)

            strokeColor =
                context.getColor(R.color.recommendation_stroke)

            val content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL

                setPadding(
                    dp(18),
                    dp(18),
                    dp(18),
                    dp(18)
                )
            }

            val titleView = TextView(context).apply {
                text = title
                textSize = 14f

                setTextColor(
                    context.getColor(R.color.recommendation_text)
                )

                setTypeface(null, Typeface.BOLD)
            }

            val descriptionView = TextView(context).apply {
                text = description
                textSize = 12f

                setTextColor(
                    context.getColor(R.color.recommendation_secondary_text)
                )

                setPadding(0, dp(8), 0, 0)
            }

            content.addView(titleView)
            content.addView(descriptionView)

            addView(content)
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 10
        }

        container.addView(card, params)
    }

    // переводит значение из dp в пиксели
    private fun dp(value: Int): Int {
        return (
                value * context.resources.displayMetrics.density
                ).toInt()
    }
}
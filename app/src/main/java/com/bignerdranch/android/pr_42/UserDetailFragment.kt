package com.bignerdranch.android.pr_42

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment

class UserDetailFragment : Fragment(R.layout.fragment_user_detail) {

    companion object {
        private const val ARG_ID = "user_id"
        fun newInstance(userId: String) = UserDetailFragment().apply {
            arguments = Bundle().apply { putString(ARG_ID, userId) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = UserStore.get(requireArguments().getString(ARG_ID).orEmpty())
        if (user == null) {
            Toast.makeText(requireContext(), "Не найдено", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }

        view.findViewById<TextView>(R.id.detail_name).text = user.name
        view.findViewById<TextView>(R.id.detail_phone).text =
            if (user.phone.isBlank()) "Телефон не указан" else user.phone
        view.findViewById<TextView>(R.id.detail_category).text = "Категория: ${user.category}"
        view.findViewById<TextView>(R.id.detail_crime).text = "Преступление: ${user.crimeTitle}"
        view.findViewById<TextView>(R.id.detail_rule).text = ruleText(user.category)

        val report = "Преступление: ${user.crimeTitle}\nКатегория: ${user.category}\nПодозреваемый: ${user.name}\nТелефон: ${user.phone.ifBlank { "не указан" }}"
        view.findViewById<TextView>(R.id.detail_report).text = report

        view.findViewById<Button>(R.id.btn_send_detail).setOnClickListener {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
                putExtra(Intent.EXTRA_SUBJECT, "Отчёт о преступлении")
            }
            startActivity(Intent.createChooser(intent, "Отправить отчёт"))
        }

        val callBtn = view.findViewById<Button>(R.id.btn_call)
        if (user.phone.isBlank()) {
            callBtn.visibility = View.GONE
        } else {
            callBtn.setOnClickListener {
                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${user.phone}"))
                try {
                    startActivity(dial)
                } catch (_: Exception) {
                    Toast.makeText(requireContext(), "Нет приложения для звонка", Toast.LENGTH_SHORT).show()
                }
            }
        }

        view.findViewById<Button>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun ruleText(category: String): String = when (category) {
        "Административное" -> "Правило: передавать контактам на А-Д (A-D)"
        "Уголовное" -> "Правило: передавать контактам на Е-П (E-P)"
        "Дисциплинарное" -> "Правило: передавать контактам на Р-Я (Q-Z)"
        else -> ""
    }
}

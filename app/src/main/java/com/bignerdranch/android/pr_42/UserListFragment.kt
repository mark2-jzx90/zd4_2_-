package com.bignerdranch.android.pr_42

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class UserListFragment : Fragment(R.layout.fragment_user_list) {

    private val categories = listOf("Административное", "Уголовное", "Дисциплинарное")
    private lateinit var adapter: UsersAdapter
    private var pickedName = ""
    private var pickedPhone = ""

    private val pickContact =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { readContact(it) }
            }
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openPicker() else Toast.makeText(requireContext(), "Нет доступа к контактам", Toast.LENGTH_SHORT).show()
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val titleInput = view.findViewById<EditText>(R.id.input_title)
        val categorySpinner = view.findViewById<Spinner>(R.id.spinner_category)
        val chooseBtn = view.findViewById<Button>(R.id.btn_choose)
        val sendBtn = view.findViewById<Button>(R.id.btn_send)
        val selectedText = view.findViewById<TextView>(R.id.text_selected)
        val list = view.findViewById<RecyclerView>(R.id.user_list)
        val empty = view.findViewById<TextView>(R.id.empty_text)

        categorySpinner.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, categories
        )

        adapter = UsersAdapter { user -> (requireActivity() as MainActivity).openUser(user.id) }
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        chooseBtn.setOnClickListener {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) openPicker() else permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }

        sendBtn.setOnClickListener {
            val crimeTitle = titleInput.text.toString().trim().ifEmpty { "Без названия" }
            val category = categorySpinner.selectedItem.toString()

            if (pickedName.isBlank()) {
                Toast.makeText(requireContext(), "Сначала выберите контакт", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!allowedForCategory(pickedName, category)) {
                Toast.makeText(
                    requireContext(),
                    "Фамилия не подходит для категории \"$category\".\n${ruleText(category)}",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            val user = User(
                name = pickedName,
                phone = pickedPhone,
                crimeTitle = crimeTitle,
                category = category
            )
            UserStore.add(requireContext(), user)

            // неявный интент: отправка отчёта
            val report = "Преступление: $crimeTitle\nКатегория: $category\nПодозреваемый: $pickedName\nТелефон: ${pickedPhone.ifBlank { "не указан" }}"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
                putExtra(Intent.EXTRA_SUBJECT, "Отчёт о преступлении")
            }
            startActivity(Intent.createChooser(sendIntent, "Отправить отчёт"))

            pickedName = ""
            pickedPhone = ""
            selectedText.text = "Подозреваемый не выбран"
            titleInput.setText("")
            refresh(empty)

            // открыть выбранного пользователя на другом фрагменте
            (requireActivity() as MainActivity).openUser(user.id)
        }

        refresh(empty)
    }

    override fun onResume() {
        super.onResume()
        view?.let { refresh(it.findViewById(R.id.empty_text)) }
    }

    private fun refresh(empty: TextView) {
        val data = UserStore.all()
        adapter.submit(data)
        empty.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openPicker() {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
        try {
            pickContact.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "Нет приложения контактов", Toast.LENGTH_SHORT).show()
        }
    }

    private fun readContact(uri: Uri) {
        var name = ""
        var id = ""
        requireContext().contentResolver.query(
            uri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null, null, null
        )?.use { c ->
            if (c.moveToFirst()) {
                id = c.getString(0) ?: ""
                name = c.getString(1) ?: ""
            }
        }

        var phone = ""
        if (id.isNotBlank()) {
            try {
                requireContext().contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                    arrayOf(id),
                    null
                )?.use { c -> if (c.moveToFirst()) phone = c.getString(0) ?: "" }
            } catch (_: SecurityException) { }
        }

        pickedName = name
        pickedPhone = phone
        view?.findViewById<TextView>(R.id.text_selected)?.text =
            if (name.isBlank()) "Подозреваемый не выбран" else "Выбран: $name ${if (phone.isNotBlank()) "($phone)" else ""}"
    }

    private fun familyName(fullName: String): String =
        fullName.trim().split(Regex("\\s+")).lastOrNull().orEmpty()

    private fun allowedForCategory(fullName: String, category: String): Boolean {
        val last = familyName(fullName)
        val first = last.firstOrNull()?.uppercaseChar() ?: return false
        val letter = if (first == 'Ё') 'Е' else first
        return when (category) {
            "Административное" -> letter in 'А'..'Д' || letter in 'A'..'D'
            "Уголовное" -> letter in 'Е'..'П' || letter in 'E'..'P'
            "Дисциплинарное" -> letter in 'Р'..'Я' || letter in 'Q'..'Z'
            else -> true
        }
    }

    private fun ruleText(category: String): String = when (category) {
        "Административное" -> "Нужны фамилии на А-Д (A-D)"
        "Уголовное" -> "Нужны фамилии на Е-П (E-P)"
        "Дисциплинарное" -> "Нужны фамилии на Р-Я (Q-Z)"
        else -> ""
    }

    // простой адаптер внутри файла, чтобы не плодить классы
    private class UsersAdapter(private val onClick: (User) -> Unit) :
        RecyclerView.Adapter<UsersAdapter.VH>() {

        private val data = mutableListOf<User>()

        fun submit(list: List<User>) {
            data.clear()
            data.addAll(list)
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.item_name)
            val info: TextView = v.findViewById(R.id.item_info)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): VH {
            val v = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_user, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = data[position]
            holder.name.text = item.name
            holder.info.text = "${item.category} • ${item.crimeTitle}"
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = data.size
    }
}

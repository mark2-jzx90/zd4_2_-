package com.bignerdranch.android.pr_42

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        UserStore.load(this)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, UserListFragment())
                .commit()
        }
    }

    fun openUser(userId: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, UserDetailFragment.newInstance(userId))
            .addToBackStack(null)
            .commit()
    }
}

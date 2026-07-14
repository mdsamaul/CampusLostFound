package com.campus.lostfound.ui.home

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.campus.lostfound.R
import com.campus.lostfound.adapter.ItemAdapter
import com.campus.lostfound.databinding.FragmentSearchBinding
import com.campus.lostfound.ui.detail.ItemDetailActivity
import com.campus.lostfound.util.UiState

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()
    private lateinit var adapter: ItemAdapter

    private val debounceHandler = Handler(Looper.getMainLooper())
    private var debounceRunnable: Runnable? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ItemAdapter { item ->
            val intent = Intent(requireContext(), ItemDetailActivity::class.java)
            intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.id)
            startActivity(intent)
        }
        binding.rvResults.layoutManager = LinearLayoutManager(requireContext())
        binding.rvResults.adapter = adapter

        setupChips()

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                debounceRunnable?.let { debounceHandler.removeCallbacks(it) }
                debounceRunnable = Runnable { viewModel.setQuery(s?.toString() ?: "") }
                debounceHandler.postDelayed(debounceRunnable!!, 350)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        viewModel.results.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Loading -> binding.emptyState.visibility = View.GONE
                is UiState.Success -> {
                    adapter.submitList(state.data)
                    binding.emptyState.visibility = if (state.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is UiState.Error -> binding.emptyState.visibility = View.VISIBLE
                else -> Unit
            }
        }

        viewModel.search()
    }

    private fun setupChips() {
        val chips = listOf(binding.chipAll, binding.chipLost, binding.chipFound)

        fun select(selected: View) {
            chips.forEach {
                it.setBackgroundResource(if (it == selected) R.drawable.bg_chip_selected else R.drawable.bg_chip)
            }
        }

        binding.chipAll.setOnClickListener {
            select(binding.chipAll)
            viewModel.setType(null)
        }
        binding.chipLost.setOnClickListener {
            select(binding.chipLost)
            viewModel.setType("LOST")
        }
        binding.chipFound.setOnClickListener {
            select(binding.chipFound)
            viewModel.setType("FOUND")
        }
        select(binding.chipAll)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        debounceRunnable?.let { debounceHandler.removeCallbacks(it) }
        _binding = null
    }
}

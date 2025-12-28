package org.chiume.pensiontracker // Your package name

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import org.chiume.pensiontracker.R // <-- THE CRITICAL IMPORT

class SettingsFragment : Fragment() {

    // Declare our repository and UI components
    private lateinit var repository: PensionDataRepository
    private lateinit var startAmountEditText: TextInputEditText
    private lateinit var dailyIncrementEditText: TextInputEditText
    private lateinit var exchangeRateEditText: TextInputEditText
    private lateinit var themeSwitch: SwitchMaterial
    private lateinit var saveButton: Button
    private lateinit var cancelButton: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Initialize the repository using the application's context
        repository = PensionDataRepository(requireActivity().applicationContext)

        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Find all our UI views from the XML layout
        startAmountEditText = view.findViewById(R.id.startAmountEditText)
        dailyIncrementEditText = view.findViewById(R.id.dailyIncrementEditText)
        exchangeRateEditText = view.findViewById(R.id.exchangeRateEditText)
        themeSwitch = view.findViewById(R.id.themeSwitch)
        saveButton = view.findViewById(R.id.saveButton)
        cancelButton = view.findViewById(R.id.cancelButton)

        // Load any existing data into the fields
        loadData()

        // --- Set Click Listeners ---

        saveButton.setOnClickListener {
            if (saveData()) {
                // If save is successful, go back to the tracker
                findNavController().popBackStack()
            }
        }

        cancelButton.setOnClickListener {
            // Just go back without saving
            findNavController().popBackStack()
        }

        themeSwitch.setOnCheckedChangeListener { _, isChecked ->
            // Save the theme preference
            repository.saveTheme(isChecked)
        }
    }

    override fun onStop() {
        super.onStop()
        // Apply the theme when leaving the settings page
        // This ensures the app opens with the correct theme next time
        repository.applyTheme()
    }

    /**
     * Loads existing data from the repository into the text fields.
     */
    private fun loadData() {
        if (repository.isDataSaved()) {
            // If data exists, show the "Cancel" button
            cancelButton.visibility = View.VISIBLE

            // Set the text fields with the saved data
            startAmountEditText.setText(repository.getMidnightStartAmount().toPlainString())
            dailyIncrementEditText.setText(repository.getDailyIncrement().toPlainString())
            exchangeRateEditText.setText(repository.getExchangeRate().toPlainString())
        } else {
            // No data saved, hide the "Cancel" button
            cancelButton.visibility = View.GONE
        }

        // Set the theme switch to the saved preference
        themeSwitch.isChecked = repository.getTheme() == "dark"
    }

    /**
     * Reads data from text fields, validates it, and saves it to the repository.
     * @return True if save was successful, False if validation failed.
     */
    private fun saveData(): Boolean {
        // Read text from fields and convert to Doubles
        val startAmount = startAmountEditText.text.toString().toDoubleOrNull()
        val dailyIncrement = dailyIncrementEditText.text.toString().toDoubleOrNull()
        val exchangeRate = exchangeRateEditText.text.toString().toDoubleOrNull()

        // Validation check
        if (startAmount == null || dailyIncrement == null || exchangeRate == null || exchangeRate <= 0) {
            Toast.makeText(context, "Please enter valid, positive numbers for all fields.", Toast.LENGTH_LONG).show()
            return false
        }

        // All good, save the data
        repository.saveSettings(
            midnightStartAmount = startAmount,
            dailyIncrement = dailyIncrement,
            exchangeRate = exchangeRate
        )

        Toast.makeText(context, "Settings Saved!", Toast.LENGTH_SHORT).show()
        return true
    }

    /**
     * Helper function to convert Double to a plain string without scientific notation.
     */
    private fun Double.toPlainString(): String {
        return this.toBigDecimal().toPlainString()
    }
}
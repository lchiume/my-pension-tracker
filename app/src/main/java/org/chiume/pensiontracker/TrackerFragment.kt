package org.chiume.pensiontracker // Your package name

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import org.chiume.pensiontracker.R // Ensure this import is correct
import nl.dionsegijn.konfetti.xml.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.text.NumberFormat
import java.util.Calendar
import java.util.Currency
import java.util.Locale
import java.util.concurrent.TimeUnit

class TrackerFragment : Fragment() {

    // --- UI Views ---
    private lateinit var pensionCounterTextView: TextView
    private lateinit var pensionCounterUsdTextView: TextView
    private lateinit var progressLabelTextView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var statWeekTextView: TextView
    private lateinit var statMonthTextView: TextView
    private lateinit var statYearTextView: TextView
    private lateinit var depositSection: LinearLayout
    private lateinit var depositAmountEditText: EditText
    private lateinit var konfettiView: KonfettiView

    // --- Logic Components ---
    private lateinit var repository: PensionDataRepository
    private val updateHandler = Handler(Looper.getMainLooper())
    private var isCounterRunning = false

    // --- Formatters ---
    private val mwkLocale = Locale("en", "MW")
    private val mwkFormat: NumberFormat = NumberFormat.getCurrencyInstance(mwkLocale).apply {
        currency = Currency.getInstance("MWK")
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    private val usdFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    // --- Lifecycle Methods ---

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        repository = PensionDataRepository(requireActivity().applicationContext)
        return inflater.inflate(R.layout.fragment_tracker, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pensionCounterTextView = view.findViewById(R.id.pensionCounterTextView)
        pensionCounterUsdTextView = view.findViewById(R.id.pensionCounterUsdTextView)
        progressLabelTextView = view.findViewById(R.id.progressLabelTextView)
        progressBar = view.findViewById(R.id.progressBar)
        statWeekTextView = view.findViewById(R.id.statWeekTextView)
        statMonthTextView = view.findViewById(R.id.statMonthTextView)
        statYearTextView = view.findViewById(R.id.statYearTextView)
        depositSection = view.findViewById(R.id.depositSection)
        depositAmountEditText = view.findViewById(R.id.depositAmountEditText)
        konfettiView = view.findViewById(R.id.konfettiView)

        view.findViewById<Button>(R.id.settingsButton).setOnClickListener {
            // Check if navigation action exists before navigating
            try {
                findNavController().navigate(R.id.action_trackerFragment_to_settingsFragment)
            } catch (e: Exception) {
                // Log error or show a message if navigation fails
                Toast.makeText(context, "Error navigating to settings", Toast.LENGTH_SHORT).show()
                // Log.e("TrackerFragment", "Navigation failed", e) // Uncomment if you want to log
            }
        }
        view.findViewById<Button>(R.id.addDepositButton).setOnClickListener {
            depositSection.visibility = View.VISIBLE
        }
        view.findViewById<Button>(R.id.cancelDepositButton).setOnClickListener {
            depositAmountEditText.text.clear()
            depositSection.visibility = View.GONE
        }
        view.findViewById<Button>(R.id.saveDepositButton).setOnClickListener {
            saveDeposit()
        }
    }

    override fun onResume() {
        super.onResume()
        checkIfDataExists()
    }

    override fun onPause() {
        super.onPause()
        stopCounter()
    }

    // --- Counter and Update Logic ---

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isCounterRunning) return
            updateDisplay()
            updateHandler.postDelayed(this, 50)
        }
    }

    private fun startCounter() {
        if (!isCounterRunning) {
            isCounterRunning = true
            updateHandler.post(updateRunnable)
        }
    }

    private fun stopCounter() {
        isCounterRunning = false
        updateHandler.removeCallbacks(updateRunnable)
    }

    private fun checkIfDataExists() {
        if (!repository.isDataSaved()) {
            Toast.makeText(context, "Welcome! Please set up your pension.", Toast.LENGTH_LONG).show()
            // *** Use post for safer navigation ***
            view?.post {
                try {
                    findNavController().navigate(R.id.action_trackerFragment_to_settingsFragment)
                } catch (e: Exception) {
                    Toast.makeText(context, "Error opening settings screen.", Toast.LENGTH_SHORT).show()
                    // Log.e("TrackerFragment", "Navigation failed in checkIfDataExists", e) // Uncomment to log
                }
            }
        } else {
            startCounter()
        }
    }


    private fun updateDisplay() {
        try { // <-- ADD TRY BLOCK
            // Get all base data from our repository
            val midnightStartAmount = repository.getMidnightStartAmount()
            val dailyIncrement = repository.getDailyIncrement()
            val startDayTimestamp = repository.getStartDayTimestamp()
            val exchangeRate = repository.getExchangeRate()

            // --- Basic Check ---
            // Check if essential views are initialized (should not happen with lateinit, but good safety check)
            if (!::pensionCounterTextView.isInitialized || !::progressBar.isInitialized) {
                // Log.e("TrackerFragment", "Views not initialized!") // Uncomment to log
                return // Exit if views aren't ready
            }

            // Handle case where dailyIncrement might be invalid/zero
            if (isNaN(dailyIncrement) || dailyIncrement <= 0) {
                pensionCounterTextView.text = mwkFormat.format(midnightStartAmount)
                if (!isNaN(exchangeRate) && exchangeRate > 0) {
                    pensionCounterUsdTextView.text = usdFormat.format(midnightStartAmount / exchangeRate)
                } else {
                    pensionCounterUsdTextView.text = "~ $ -.--"
                }
                progressLabelTextView.text = "Today's Progress: 0.00% (+0.00)"
                progressBar.progress = 0
                if (::statWeekTextView.isInitialized) statWeekTextView.text = mwkFormat.format(0.0) // Add checks for optional views too
                if (::statMonthTextView.isInitialized) statMonthTextView.text = mwkFormat.format(0.0)
                if (::statYearTextView.isInitialized) statYearTextView.text = mwkFormat.format(0.0)
                return // Exit early if no increment
            }

            // --- Calculations ---
            val now = System.currentTimeMillis()
            val msSinceStartDay = now - startDayTimestamp
            val incrementPerMs = dailyIncrement / 86_400_000.0 // (24 * 60 * 60 * 1000)
            val currentTotal = midnightStartAmount + (msSinceStartDay * incrementPerMs)

            // Today's progress
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val startOfToday = Calendar.getInstance().apply {
                set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val msSinceTodayMidnight = now - startOfToday
            val progressPercentage = (msSinceTodayMidnight.toDouble() / 86_400_000.0)
            val accruedToday = dailyIncrement * progressPercentage

            // At a Glance stats
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sunday = 1, Monday = 2
            val daysSinceMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
            val accruedThisWeek = (daysSinceMonday * dailyIncrement) + accruedToday

            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val accruedThisMonth = ((dayOfMonth - 1) * dailyIncrement) + accruedToday

            val projectedYearly = dailyIncrement * 365.25

            // --- Update UI Elements ---
            pensionCounterTextView.text = mwkFormat.format(currentTotal)
            if (!isNaN(exchangeRate) && exchangeRate > 0) {
                pensionCounterUsdTextView.text = usdFormat.format(currentTotal / exchangeRate)
            } else {
                pensionCounterUsdTextView.text = "~ $ -.--" // Handle invalid exchange rate
            }

            val formattedAccruedToday = mwkFormat.format(accruedToday).replace(mwkFormat.currency?.symbol ?: "MWK", "").trim()
            progressLabelTextView.text = "Today's Progress: ${String.format("%.2f", progressPercentage * 100)}% (+${formattedAccruedToday})"
            progressBar.progress = (progressPercentage * 10000).toInt() // Max is 10000

            // Add checks before updating stats views
            if (::statWeekTextView.isInitialized) statWeekTextView.text = mwkFormat.format(accruedThisWeek)
            if (::statMonthTextView.isInitialized) statMonthTextView.text = mwkFormat.format(accruedThisMonth)
            if (::statYearTextView.isInitialized) statYearTextView.text = mwkFormat.format(projectedYearly)

            checkMilestone(currentTotal)

        } catch (e: Exception) { // <-- CATCH ANY EXCEPTION
            // Log the error or show a simple toast
            // Log.e("TrackerFragment", "Error in updateDisplay", e) // Uncomment to log detailed error
            Toast.makeText(context, "Error updating display: ${e.message}", Toast.LENGTH_LONG).show()
            stopCounter() // Stop the loop if there's an error
        }
    }

    private fun saveDeposit() {
        val depositAmount = depositAmountEditText.text.toString().toDoubleOrNull()

        if (depositAmount == null || depositAmount <= 0) {
            Toast.makeText(context, "Please enter a valid, positive deposit amount.", Toast.LENGTH_SHORT).show()
            return
        }
        repository.saveDeposit(depositAmount)
        depositAmountEditText.text.clear()
        depositSection.visibility = View.GONE
        Toast.makeText(context, "Deposit Added!", Toast.LENGTH_SHORT).show()
        updateDisplay()
    }

    private fun checkMilestone(currentTotal: Double) {
        val lastMilestone = repository.getLastMilestone()
        val nextMilestone = lastMilestone + PensionDataRepository.MILESTONE_AMOUNT
        if (currentTotal >= nextMilestone) {
            val newMilestone = (currentTotal.toLong() / PensionDataRepository.MILESTONE_AMOUNT) * PensionDataRepository.MILESTONE_AMOUNT
            repository.saveLastMilestone(newMilestone)
            triggerCelebration()
        }
    }
    private fun triggerCelebration() {
        view?.let { // Ensure view is not null
            val konfettiView = it.findViewById<KonfettiView>(R.id.konfettiView)
            val party = Party(
                speed = 0f,
                maxSpeed = 30f,
                damping = 0.9f,
                spread = 360,
                colors = listOf(0xfce18a, 0xff726d, 0xf4306d, 0xb48def),
                emitter = Emitter(duration = 100, TimeUnit.MILLISECONDS).max(100),
                position = Position.Relative(0.5, 0.3)
            )
            konfettiView.start(party)
        }
    }
}

// Helper function to check for NaN (Not a Number) - useful for exchange rate
fun isNaN(value: Double?): Boolean {
    return value == null || value.isNaN() || value.isInfinite()
}
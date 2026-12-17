package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.ExpenseLog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ExpenseEstimatorActivity extends AppCompatActivity {

    private String budgetMode = "comfort";
    private int people = 1;
    private int days = 1;
    private int stayRate = 800, foodRate = 400, transportRate = 200, ticketsRate = 100;

    private TextView tvPeople, tvDays, tvStay, tvFood, tvTransport, tvTickets, tvPlannedTotal, tvSpentSummary;
    private Slider sbStay, sbFood, sbTransport, sbTickets;
    private View barStay, barFood, barTransport, barTickets;
    private LinearProgressIndicator pbSpent;
    private RecyclerView rvExpenses;
    private ExpenseAdapter expenseAdapter;

    private LocalSathiDbHelper db;
    private SessionManager session;
    private long userId;
    private int totalSpent = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_expense_estimator);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        db = LocalSathiDbHelper.getInstance(this);
        userId = session.getActiveUserId();
        budgetMode = session.getBudgetMode();

        ImageButton btnBack = findViewById(R.id.btnBackExpense);
        MaterialButtonToggleGroup tgPreset = findViewById(R.id.tgBudgetPreset);
        Button btnPeopleMinus = findViewById(R.id.btnPeopleMinus);
        Button btnPeoplePlus = findViewById(R.id.btnPeoplePlus);
        Button btnDaysMinus = findViewById(R.id.btnDaysMinus);
        Button btnDaysPlus = findViewById(R.id.btnDaysPlus);
        Button btnSuggestions = findViewById(R.id.btnViewBudgetSuggestions);

        tvPeople = findViewById(R.id.tvPeopleCount);
        tvDays = findViewById(R.id.tvDaysCount);
        tvStay = findViewById(R.id.tvStayRate);
        tvFood = findViewById(R.id.tvFoodRate);
        tvTransport = findViewById(R.id.tvTransportRate);
        tvTickets = findViewById(R.id.tvTicketsRate);
        tvPlannedTotal = findViewById(R.id.tvPlannedTotal);
        tvSpentSummary = findViewById(R.id.tvSpentSummary);

        barStay = findViewById(R.id.barSegStay);
        barFood = findViewById(R.id.barSegFood);
        barTransport = findViewById(R.id.barSegTransport);
        barTickets = findViewById(R.id.barSegTickets);

        sbStay = findViewById(R.id.sbStay);
        sbFood = findViewById(R.id.sbFood);
        sbTransport = findViewById(R.id.sbTransport);
        sbTickets = findViewById(R.id.sbTickets);
        pbSpent = findViewById(R.id.pbSpent);

        EditText etAmount = findViewById(R.id.etLogAmount);
        Spinner spCat = findViewById(R.id.spLogCategory);
        EditText etNote = findViewById(R.id.etLogNote);
        Button btnAdd = findViewById(R.id.btnAddExpense);
        rvExpenses = findViewById(R.id.rvExpenses);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        expenseAdapter = new ExpenseAdapter();
        rvExpenses.setAdapter(expenseAdapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {
                int pos = vh.getBindingAdapterPosition();
                if (pos >= 0 && pos < expenseAdapter.getCurrentList().size()) {
                    deleteExpenseWithUndo(expenseAdapter.getCurrentList().get(pos));
                }
            }
        }).attachToRecyclerView(rvExpenses);

        String[] cats = {"Food", "Stay", "Local Transport", "Entry Tickets"};
        spCat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats));

        btnBack.setOnClickListener(v -> finish());

        tgPreset.check("premium".equals(budgetMode) ? R.id.btnPremiumMode : R.id.btnComfortMode);
        applyPreset(budgetMode);

        tgPreset.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            applyPreset(checkedId == R.id.btnPremiumMode ? "premium" : "comfort");
        });

        btnPeopleMinus.setOnClickListener(v -> {
            if (people > 1) people--;
            updateBudgetUI();
        });
        btnPeoplePlus.setOnClickListener(v -> {
            people++;
            updateBudgetUI();
        });
        btnDaysMinus.setOnClickListener(v -> {
            if (days > 1) days--;
            updateBudgetUI();
        });
        btnDaysPlus.setOnClickListener(v -> {
            days++;
            updateBudgetUI();
        });

        Slider.OnChangeListener sliderListener = (slider, value, fromUser) -> {
            if (!fromUser) return;
            int rounded = Math.round(value);
            if (slider == sbStay) stayRate = rounded;
            else if (slider == sbFood) foodRate = rounded;
            else if (slider == sbTransport) transportRate = rounded;
            else if (slider == sbTickets) ticketsRate = rounded;
            updateBudgetUI();
        };

        sbStay.addOnChangeListener(sliderListener);
        sbFood.addOnChangeListener(sliderListener);
        sbTransport.addOnChangeListener(sliderListener);
        sbTickets.addOnChangeListener(sliderListener);

        btnSuggestions.setOnClickListener(v -> {
            session.setBudgetMode(budgetMode);
            startActivity(new Intent(this, SuggestionsActivity.class));
        });

        btnAdd.setOnClickListener(v -> {
            String amtStr = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
            if (amtStr.isEmpty()) {
                Toast.makeText(this, "Enter amount in ₹", Toast.LENGTH_SHORT).show();
                return;
            }
            int amt = Integer.parseInt(amtStr);
            if (amt <= 0) return;
            String cat = cats[spCat.getSelectedItemPosition()];
            String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";
            if (note.isEmpty()) note = cat;
            String date = new SimpleDateFormat("dd MMM", Locale.getDefault()).format(new Date());
            db.addExpense(userId, amt, cat, note, date);
            etAmount.setText("");
            etNote.setText("");
            loadExpenses();
        });

        loadExpenses();
    }

    private void deleteExpenseWithUndo(ExpenseLog log) {
        db.deleteExpense(log.id);
        loadExpenses();
        Snackbar.make(rvExpenses, R.string.item_deleted, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    db.addExpense(userId, log.amount, log.category, log.note, log.dateLabel);
                    loadExpenses();
                }).show();
    }

    private void applyPreset(String mode) {
        budgetMode = mode;
        session.setBudgetMode(mode);
        if ("premium".equals(mode)) {
            stayRate = 3000;
            foodRate = 1100;
            transportRate = 600;
            ticketsRate = 300;
        } else {
            stayRate = 800;
            foodRate = 400;
            transportRate = 200;
            ticketsRate = 100;
        }
        sbStay.setValue(stayRate);
        sbFood.setValue(foodRate);
        sbTransport.setValue(transportRate);
        sbTickets.setValue(ticketsRate);
        updateBudgetUI();
    }

    private int getPlannedTotal() {
        return people * days * (stayRate + foodRate + transportRate + ticketsRate);
    }

    private void updateBudgetUI() {
        tvPeople.setText(String.valueOf(people));
        tvDays.setText(String.valueOf(days));
        tvStay.setText("Stay: ₹" + stayRate + "/day");
        tvFood.setText("Food: ₹" + foodRate + "/day");
        tvTransport.setText("Local Transport: ₹" + transportRate + "/day");
        tvTickets.setText("Entry Tickets: ₹" + ticketsRate + "/day");
        tvPlannedTotal.setText("Planned Total (" + people + " × " + days + "d): ₹" + getPlannedTotal());

        setBarWeight(barStay, Math.max(1, stayRate));
        setBarWeight(barFood, Math.max(1, foodRate));
        setBarWeight(barTransport, Math.max(1, transportRate));
        setBarWeight(barTickets, Math.max(1, ticketsRate));
        refreshSpentProgress();
    }

    private void setBarWeight(View v, int weight) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = weight;
        v.setLayoutParams(lp);
    }

    private void refreshSpentProgress() {
        int planned = getPlannedTotal();
        int remaining = planned - totalSpent;
        int pct = planned > 0 ? Math.min(100, Math.round((totalSpent * 100f) / planned)) : 0;
        pbSpent.setProgress(pct);
        boolean over = remaining < 0;
        pbSpent.setIndicatorColor(ContextCompat.getColor(this,
                over ? R.color.sos_red : R.color.success_green));
        String remText = remaining >= 0 ? ("₹" + remaining + " left") : ("Over by ₹" + Math.abs(remaining));
        tvSpentSummary.setText("Spent: ₹" + totalSpent + "  ·  " + remText);
        tvSpentSummary.setTextColor(ContextCompat.getColor(this,
                over ? R.color.sos_red : R.color.text_primary));
    }

    private void loadExpenses() {
        List<ExpenseLog> logs = db.getExpenses(userId);
        totalSpent = 0;
        for (ExpenseLog e : logs) totalSpent += e.amount;
        refreshSpentProgress();
        expenseAdapter.submitList(logs);
    }

    private class ExpenseAdapter extends ListAdapter<ExpenseLog, ExpVH> {
        protected ExpenseAdapter() {
            super(new DiffUtil.ItemCallback<ExpenseLog>() {
                @Override
                public boolean areItemsTheSame(@NonNull ExpenseLog a, @NonNull ExpenseLog b) {
                    return a.id == b.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ExpenseLog a, @NonNull ExpenseLog b) {
                    return a.amount == b.amount && Objects.equals(a.note, b.note)
                            && Objects.equals(a.category, b.category);
                }
            });
        }

        @NonNull
        @Override
        public ExpVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ExpVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ExpVH h, int pos) {
            ExpenseLog e = getItem(pos);
            h.tvNote.setText(e.note);
            h.tvMeta.setText(e.category + " · " + e.dateLabel);
            h.tvAmount.setText("₹" + e.amount);
            h.btnDel.setOnClickListener(v -> deleteExpenseWithUndo(e));
        }
    }

    static class ExpVH extends RecyclerView.ViewHolder {
        final TextView tvNote, tvMeta, tvAmount;
        final ImageButton btnDel;

        ExpVH(@NonNull View itemView) {
            super(itemView);
            tvNote = itemView.findViewById(R.id.tvExpenseNote);
            tvMeta = itemView.findViewById(R.id.tvExpenseMeta);
            tvAmount = itemView.findViewById(R.id.tvExpenseAmount);
            btnDel = itemView.findViewById(R.id.btnDeleteExpense);
        }
    }
}

package com.localsathi.app.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.localsathi.app.R;
import com.localsathi.app.service.GoogleMapsRestClient;

public class LocalBotSheetFragment extends BottomSheetDialogFragment {

    private LinearLayout llMessages;
    private NestedScrollView svChat;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            FrameLayout sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(sheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                int maxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.78f);
                ViewGroup.LayoutParams lp = sheet.getLayoutParams();
                lp.height = maxH;
                sheet.setLayoutParams(lp);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_local_bot, container, false);
        llMessages = v.findViewById(R.id.llBotMessages);
        svChat = v.findViewById(R.id.svBotChat);
        EditText etInput = v.findViewById(R.id.etBotInput);
        Button btnSend = v.findViewById(R.id.btnBotSend);
        Button btnClear = v.findViewById(R.id.btnBotClear);

        addBubble(getString(R.string.bot_welcome), false);

        btnClear.setOnClickListener(x -> {
            llMessages.removeAllViews();
            addBubble(getString(R.string.bot_cleared), false);
        });

        btnSend.setOnClickListener(x -> {
            String msg = etInput.getText() != null ? etInput.getText().toString().trim() : "";
            if (msg.isEmpty()) return;
            etInput.setText("");
            addBubble(msg, true);
            btnSend.setEnabled(false);

            GoogleMapsRestClient.askLocalSathiAi(msg, reply -> {
                if (isAdded()) {
                    addBubble(reply, false);
                    btnSend.setEnabled(true);
                }
            });
        });

        return v;
    }

    private void addBubble(String text, boolean isUser) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(14f);
        tv.setPadding(30, 20, 30, 20);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(8, 8, 8, 10);
        lp.gravity = isUser ? Gravity.END : Gravity.START;
        tv.setLayoutParams(lp);

        if (isUser) {
            tv.setBackgroundResource(R.drawable.bg_bot_user);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_dark));
        } else {
            tv.setBackgroundResource(R.drawable.bg_bot_assistant);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        }

        llMessages.addView(tv);
        svChat.post(() -> svChat.fullScroll(View.FOCUS_DOWN));
    }
}

package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.assistant.ConfirmedActionView;

public record ConfirmedActionResponse(
        TransactionResponse executed,
        String message
) {

    public static ConfirmedActionResponse from(ConfirmedActionView view) {
        return new ConfirmedActionResponse(
                TransactionResponse.from(view.executed()),
                view.message()
        );
    }
}

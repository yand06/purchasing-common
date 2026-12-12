package com.laawe.purchasing.common.exception;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.i18n.Translator;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final ResponseCode responseCode;

    public BusinessException(ResponseCode responseCode) {
        super(Translator.toLocale(responseCode.getMessageKey()));
        this.responseCode = responseCode;
    }

    public BusinessException(ResponseCode responseCode, String customMessage) {
        super(customMessage);
        this.responseCode = responseCode;
    }
}

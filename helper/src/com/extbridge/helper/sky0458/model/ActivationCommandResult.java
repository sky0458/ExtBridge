package com.extbridge.helper.sky0458.model;
/** Output is diagnostic only; never interpret process exit as trusted Binder connection. */
public final class ActivationCommandResult {
    public final int code;
    public final String output;
    public ActivationCommandResult(int code,String output){this.code=code;this.output=output;}
}

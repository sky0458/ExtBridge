package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.InputStatusDomain;
import com.extbridge.daemon.service.InputStatusService;
public final class InputStatusGraph{
    public static InputStatusService create(){return new InputStatusService(new InputStatusDomain());}
}

package com.extbridge.helper.sky0458.model;

/** v1 status fields/defaults shared by transport codec and legacy UI facade. */
public class LegacyStatusRecord extends LegacyPollTypes.Status {
        public int physW = 0;
        public int physH = 0;
        public float physFps = 60f;
        public int virtW = 2560;
        public int virtH = 1440;
        public int virtDpi = 240;
        public float virtFps = 60f;
        public int inputToExt = 1;
        public int cursorX = 1280;
        public int cursorY = 720;
        public int extInputCnt = 0;
        public String modesRaw = "";
        public String renderMode = "NONE";
        public int fullscreenPolicy = 1;
        public int virtRot = 0;
        public int injectStatus = 1;
        public int splitActive = 0;
        public int splitRatioPct = 50;
        public String splitSlot0Pkg = "";
        public String splitSlot1Pkg = "";
        public int mirrorSideMode = 1;
        public int d0W = 0;
        public int d0H = 0;
        public int mirX = 0;
        public int mirY = 0;
        public int mirW = 0;
        public int mirH = 0;
    }

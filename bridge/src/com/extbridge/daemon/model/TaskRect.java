package com.extbridge.daemon.model;
/** Immutable neutral task bounds. Empty rect retains legacy fullscreen request semantics. */
public final class TaskRect {
    public final int left,top,right,bottom;
    public TaskRect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
    public boolean same(TaskRect r){return r!=null&&left==r.left&&top==r.top&&right==r.right&&bottom==r.bottom;}
}

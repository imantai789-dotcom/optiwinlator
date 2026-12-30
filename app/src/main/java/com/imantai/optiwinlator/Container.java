package com.imantai.optiwinlator;

public class Container {
    public final String id;
    public String name;
    public String profile;
    public int memoryMb;

    public Container(String id, String name, String profile, int memoryMb) {
        this.id = id;
        this.name = name;
        this.profile = profile;
        this.memoryMb = memoryMb;
    }
}

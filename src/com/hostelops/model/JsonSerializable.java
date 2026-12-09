package com.hostelops.model;

import java.util.Map;

/** Objects that can be sent to the web frontend as JSON. */
public interface JsonSerializable {
    Map<String, Object> toMap();
}

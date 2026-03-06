package com.malinghan.marketpulse.message;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class RequestMessage implements Serializable {
    private String op;
    private List<String> topic;
    private String method;
    private String operate;
    private List<String> params;
}

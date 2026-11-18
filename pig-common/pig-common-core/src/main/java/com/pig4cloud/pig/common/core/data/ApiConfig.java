package com.pig4cloud.pig.common.core.data;

import lombok.Data;
import java.io.Serializable;

@Data
public class ApiConfig implements Serializable {
    private String path;
    private String method;
}

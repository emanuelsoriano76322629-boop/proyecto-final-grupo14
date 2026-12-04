package com.stepmatch.controller;

import com.stepmatch.config.ReplicaInfo;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.stepmatch.controller")
public class ReplicaAdvice {

    @ModelAttribute("replica")
    public String replica() {
        return ReplicaInfo.nombre();
    }
}
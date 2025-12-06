package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 最简单的测试控制器
 */
@RestController
@RequestMapping("/simple")
public class SimpleController {

    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("SimpleController测试成功！");
    }
}
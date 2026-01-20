package com.fickle.langchanin4j.service;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Service;

/**
 * @author Administrator
 * @date 2026/1/20
 * @apiNote 大模型工具类
 */
@Service
public class ToolsService {

    /**
     * 通过@Tool注解，标识什么时候大模型需要调用此工具
     * @param address @P注解是标识大模型应该提取的内容，并作为工具参数传入
     * @return 返回工具调用结果
     */
    @Tool("某个地区的天气怎么样")
    public String getWeather(@P("地址") String address){
        // TODO 具体工具执行
        return "";
    }

    @Tool("退票")
    public String cancelBooking(@P("车次号") String bookingNumber,
                                @P("姓名") String name){
        // TODO 具体工具执行
        return "退票成功";
    }

}

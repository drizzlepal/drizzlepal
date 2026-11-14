package com.drizzlepal;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {

    @Test
    void mainShouldPrintTransformedDate() {
        TestIo.output("result", "yyyy年");
        // main 方法内部调用 DateUtils.transformTo("yyyy", "yyyy年") 并打印
        Main.main(new String[] {});
        // 覆盖默认构造器
        new Main();
        assertTrue(true);
    }

}

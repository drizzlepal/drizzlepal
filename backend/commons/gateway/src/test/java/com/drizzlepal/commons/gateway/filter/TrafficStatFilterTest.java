package com.drizzlepal.commons.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;
import com.drizzlepal.commons.test.TestIo;

class TrafficStatFilterTest {

    /** 记录统计上报的参数。 */
    private static final class RecordingStatisticsService extends TrafficStatisticsService {

        private final List<String[]> records = new ArrayList<>();

        private RecordingStatisticsService() {
            super(null);
        }

        @Override
        public void record(String method, String path, int status) {
            records.add(new String[] { method, path, String.valueOf(status) });
        }

    }

    @Test
    void recordsMethodPathAndStatusAfterChain() throws Exception {
        RecordingStatisticsService statisticsService = new RecordingStatisticsService();
        TrafficStatFilterOrder03 filter = new TrafficStatFilterOrder03(statisticsService);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/tags");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(404);

        filter.doFilter(request, response, (req, res) -> {});

        TestIo.input("uri", "/api/tags");
        TestIo.output("recordCount", statisticsService.records.size());
        TestIo.output("method", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[0]);
        TestIo.output("path", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[1]);
        TestIo.output("status", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[2]);
        assertEquals(1, statisticsService.records.size());
        assertEquals("POST", statisticsService.records.get(0)[0]);
        assertEquals("/api/tags", statisticsService.records.get(0)[1]);
        assertEquals("404", statisticsService.records.get(0)[2]);
    }

}

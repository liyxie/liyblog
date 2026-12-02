package com.liy.utils;

import com.liy.entity.Job;
import com.liy.exception.BusinessException;
import com.liy.quartz.JobTarget;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.ApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class JobInvokeTest {
    public static class Jobs implements JobTarget {
        String received;
        public void record(String value) { received = value; }
    }

    @Test
    void resolvesRegisteredTasksByBeanOrClassName() throws Exception {
        ApplicationContext context = mock(ApplicationContext.class);
        Jobs jobs = new Jobs();
        when(context.getBeansOfType(JobTarget.class)).thenReturn(Map.of("jobs", jobs));
        try (MockedStatic<SpringUtil> spring = mockStatic(SpringUtil.class)) {
            spring.when(SpringUtil::getApplicationContext).thenReturn(context);
            Job job = new Job();
            job.setInvokeTarget("jobs.record('first')");
            JobInvokeUtil.invokeMethod(job);
            assertThat(jobs.received).isEqualTo("first");
            job.setInvokeTarget(Jobs.class.getName() + ".record('second')");
            JobInvokeUtil.invokeMethod(job);
            assertThat(jobs.received).isEqualTo("second");
            assertThatThrownBy(() -> JobInvokeUtil.validate("unregistered.record('text')"))
                    .isInstanceOf(BusinessException.class);
        }
    }
}

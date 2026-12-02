package com.liy.service.impl;

import com.liy.entity.Job;
import com.liy.mapper.JobMapper;
import com.liy.utils.ScheduleUtil;
import org.junit.jupiter.api.Test;
import org.quartz.Scheduler;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class JobDeletionTest {
    @Test
    void deletesThePersistedJobKeyAndRestoresItsPausedScheduleOnRollback() throws Exception {
        Job job = new Job();
        job.setJobId(7L);
        job.setJobGroup("reports");
        job.setStatus("1");
        job.setMisfirePolicy("0");
        job.setCronExpression("0 0 12 * * ?");
        Scheduler scheduler = mock(Scheduler.class);
        JobMapper mapper = mock(JobMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(job));
        JobServiceImpl service = new JobServiceImpl(scheduler, null);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);

        TransactionSynchronizationManager.initSynchronization();
        try {
            service.deleteJob(List.of(7L, 8L));
            verify(mapper).deleteByIds(List.of(7L));
            verify(scheduler).deleteJobs(List.of(ScheduleUtil.getJobKey(7L, "reports")));
            for (TransactionSynchronization callback : TransactionSynchronizationManager.getSynchronizations()) {
                callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
            verify(scheduler).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
            verify(scheduler).pauseJob(ScheduleUtil.getJobKey(7L, "reports"));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}

package com.youzi.afe.engine;

import com.youzi.afe.engine.model.CompleteTaskRequest;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.RejectTaskRequest;
import com.youzi.afe.engine.model.StartProcessRequest;
import com.youzi.afe.mysql.domain.ProcessTask;

import java.util.List;

public interface ProcessEngine {
    EngineResult startProcess(StartProcessRequest request);

    EngineResult completeTask(CompleteTaskRequest request);

    EngineResult rejectTask(RejectTaskRequest request);

    List<ProcessTask> getCurrentTasks(Long instanceId);
}

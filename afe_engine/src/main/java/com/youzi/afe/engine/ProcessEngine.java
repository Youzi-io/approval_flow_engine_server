package com.youzi.afe.engine;

import com.youzi.afe.engine.model.CompleteTaskRequest;
import com.youzi.afe.engine.model.AddSignTaskRequest;
import com.youzi.afe.engine.model.DelegateTaskRequest;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.MigrateProcessRequest;
import com.youzi.afe.engine.model.ProcessControlRequest;
import com.youzi.afe.engine.model.ProcessGraphResult;
import com.youzi.afe.engine.model.RejectTaskRequest;
import com.youzi.afe.engine.model.RemoveSignTaskRequest;
import com.youzi.afe.engine.model.StartProcessRequest;
import com.youzi.afe.engine.model.TimeoutHandleRequest;
import com.youzi.afe.engine.model.TransferTaskRequest;
import com.youzi.afe.engine.model.UrgeTaskRequest;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;

import java.util.List;

public interface ProcessEngine {
    EngineResult startProcess(StartProcessRequest request);

    EngineResult completeTask(CompleteTaskRequest request);

    EngineResult rejectTask(RejectTaskRequest request);

    List<ProcessTask> getCurrentTasks(Long instanceId);

    ProcessInstance withdrawProcess(ProcessControlRequest request);

    ProcessTask transferTask(TransferTaskRequest request);

    ProcessTask delegateTask(DelegateTaskRequest request);

    List<ProcessTask> addSignTasks(AddSignTaskRequest request);

    ProcessTask removeSignTask(RemoveSignTaskRequest request);

    ProcessTask urgeTask(UrgeTaskRequest request);

    int handleTimeoutTasks(TimeoutHandleRequest request);

    ProcessInstance suspendProcess(ProcessControlRequest request);

    ProcessInstance resumeProcess(ProcessControlRequest request);

    ProcessInstance terminateProcess(ProcessControlRequest request);

    ProcessInstance migrateProcessVersion(MigrateProcessRequest request);

    ProcessGraphResult getProcessGraph(Long instanceId);
}

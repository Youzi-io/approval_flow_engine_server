package com.youzi.afe.engine.model;

import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EngineResult {
    private ProcessInstance instance;
    private List<ProcessTask> tasks = new ArrayList<>();
}

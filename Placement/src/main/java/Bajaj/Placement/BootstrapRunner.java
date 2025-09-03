package Bajaj.placement;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class BootstrapRunner implements ApplicationRunner {

    private final HiringFlowService hiringFlowService;

    public BootstrapRunner(HiringFlowService hiringFlowService) {
        this.hiringFlowService = hiringFlowService;
    }

    @Override
    public void run(ApplicationArguments args) {
        hiringFlowService.execute(); // start the flow automatically
    }
}

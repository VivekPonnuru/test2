package com.progressrail.lts.events.ms.openfeignclients;

import com.progressrail.lts.alerts.common.dto.AlertSendEmailRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "alert-service", url = "${lts.svc.url.base.alerts}")
public interface AlertServiceClient {

    @PostMapping("${lts.svc.url.endpoint.alerts.sendMail}")
    String createAlerts(@RequestBody AlertSendEmailRequestDto alertSendEmailRequestDto);

}

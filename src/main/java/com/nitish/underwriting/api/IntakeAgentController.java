package com.nitish.underwriting.api;

import com.nitish.underwriting.intake.IntakeAgent;
import com.nitish.underwriting.intake.IntakeResult;
import com.nitish.underwriting.intake.OutputMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/intake")
public class IntakeAgentController {

    public record ApplicationTextRequest(@NotBlank @Size(max = 4000) String text) {}

    private final IntakeAgent intakeAgent;

    public IntakeAgentController(IntakeAgent intakeAgent) {
        this.intakeAgent = intakeAgent;
    }

    @PostMapping("/applications")
    public ResponseEntity<IntakeResult> submit(@Valid @RequestBody ApplicationTextRequest request,
                                               @RequestParam(defaultValue = "PROMPT") OutputMode mode) {
        IntakeResult result = intakeAgent.process(request.text(), mode);
        HttpStatus httpStatus = result.status() == IntakeResult.Status.EXTRACTION_FAILED
                ? HttpStatus.BAD_GATEWAY
                : HttpStatus.OK;
        return ResponseEntity.status(httpStatus).body(result);
    }
}
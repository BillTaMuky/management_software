package com.example.management_software.web.api;

import com.example.management_software.service.BoardService;
import com.example.management_software.service.BoardService.MoveResult;
import com.example.management_software.service.ForbiddenException;
import com.example.management_software.service.NotFoundException;
import com.example.management_software.service.RuleViolationException;
import com.example.management_software.web.form.Forms.StatusMoveRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Єдиний JSON-ендпоінт: переміщення картки на дошці (UC12). */
@RestController
public class BoardApiController {

    private final BoardService boards;

    public BoardApiController(BoardService boards) {
        this.boards = boards;
    }

    @PatchMapping("/api/tasks/{id}/status")
    public ResponseEntity<Map<String, Object>> move(@PathVariable Long id, @Valid @RequestBody StatusMoveRequest body) {
        MoveResult r = boards.changeStatus(id, body.statusId(), body.beforeTaskId());
        if (!r.result().isAllowed()) {
            return ResponseEntity.status(r.result().httpStatus()).body(Map.of("message", r.result().message()));
        }
        return ResponseEntity.ok(Map.of("counts", r.counts()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Map<String, Object>> forbidden(ForbiddenException e) {
        return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(NotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(RuleViolationException.class)
    public ResponseEntity<Map<String, Object>> rule(RuleViolationException e) {
        return ResponseEntity.status(409).body(Map.of("message", e.getMessage()));
    }
}

package ru.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.apache.commons.lang3.exception.ExceptionUtils.getStackTrace;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
public class ChatController {
    @Qualifier("gitChatClient")
    private final ChatClient gitChatClient;
    @Qualifier("genericChatClient")
    private final ChatClient genericChatClient;

    @PostMapping("/codegen")
    public ResponseEntity<String> codegen(@RequestBody String request) {
        try {
            return ResponseEntity.status(OK).body(
                    gitChatClient.prompt()
                            .user(request)
                            .call()
                            .content());
        } catch (Exception e) {
            log.error(getStackTrace(e));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(getStackTrace(e));
        }
    }

    @PostMapping("/answer")
    public ResponseEntity<String> answer(@RequestBody String request) {
        try {
            return ResponseEntity.status(OK).body(
                    genericChatClient.prompt()
                            .user(request)
                            .call()
                            .content());
        } catch (Exception e) {
            log.error(getStackTrace(e));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(getStackTrace(e));
        }
    }
}

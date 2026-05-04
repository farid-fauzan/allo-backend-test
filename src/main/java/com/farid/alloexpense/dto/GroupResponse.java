package com.farid.alloexpense.dto;

import java.util.List;

public class GroupResponse {
    private Long id;
    private String name;
    private List<ParticipantResponse> participants;

    public GroupResponse(Long id, String name, List<ParticipantResponse> participants) {
        this.id = id;
        this.name = name;
        this.participants = participants;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public List<ParticipantResponse> getParticipants() { return participants; }

    public static class ParticipantResponse {
        private Long id;
        private String name;

        public ParticipantResponse(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
    }
}

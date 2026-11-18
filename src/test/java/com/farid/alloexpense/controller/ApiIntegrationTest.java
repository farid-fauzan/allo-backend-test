package com.farid.alloexpense.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void fullFlow_createGroupAddExpenseAndSettle() throws Exception {
        MvcResult group = mvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Trip\",\"participants\":[\"Alice\",\"Bob\",\"Charlie\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.participants.length()").value(3))
                .andReturn();
        long groupId = idOf(group, "$.id");
        long alice = idOf(group, "$.participants[0].id");
        long bob = idOf(group, "$.participants[1].id");
        long charlie = idOf(group, "$.participants[2].id");

        mvc.perform(post("/api/groups/" + groupId + "/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson(300000, alice, alice, bob, charlie)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paidBy").value("Alice"));

        mvc.perform(get("/api/groups/" + groupId + "/settlement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service_charge_pct").value(8))
                .andExpect(jsonPath("$.service_charge_amount").value(24000.00))
                .andExpect(jsonPath("$.grandTotal").value(324000.00))
                .andExpect(jsonPath("$.settlements.length()").value(2));
    }

    @Test
    void nullBeneficiaryId_isRejectedWith400() throws Exception {
        MvcResult group = createGroup("G", "A", "B");
        long groupId = idOf(group, "$.id");
        long payer = idOf(group, "$.participants[0].id");

        mvc.perform(post("/api/groups/" + groupId + "/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"X\",\"amount\":10,\"paidByParticipantId\":" + payer
                                + ",\"beneficiaryParticipantIds\":[null]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateBeneficiaryIds_areRejectedWith400() throws Exception {
        MvcResult group = createGroup("D", "A", "B");
        long groupId = idOf(group, "$.id");
        long payer = idOf(group, "$.participants[0].id");
        long bob = idOf(group, "$.participants[1].id");

        mvc.perform(post("/api/groups/" + groupId + "/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson(10, payer, bob, bob)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Duplicate beneficiary participant IDs are not allowed"));
    }

    @Test
    void unknownGroup_returns404() throws Exception {
        mvc.perform(get("/api/groups/999999999/settlement"))
                .andExpect(status().isNotFound());
    }

    private MvcResult createGroup(String name, String... participants) throws Exception {
        StringBuilder list = new StringBuilder();
        for (String p : participants) {
            if (list.length() > 0) list.append(',');
            list.append('"').append(p).append('"');
        }
        return mvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"participants\":[" + list + "]}"))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private static String expenseJson(long amount, long payer, long... beneficiaries) {
        StringBuilder ids = new StringBuilder();
        for (long b : beneficiaries) {
            if (ids.length() > 0) ids.append(',');
            ids.append(b);
        }
        return "{\"description\":\"Expense\",\"amount\":" + amount
                + ",\"paidByParticipantId\":" + payer
                + ",\"beneficiaryParticipantIds\":[" + ids + "]}";
    }

    private static long idOf(MvcResult result, String path) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), path)).longValue();
    }
}

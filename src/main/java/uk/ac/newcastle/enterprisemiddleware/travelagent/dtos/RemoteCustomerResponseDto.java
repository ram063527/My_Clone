package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RemoteCustomerResponseDto {

    @JsonProperty("id")
    private Long customerId;
    private String email;

    public RemoteCustomerResponseDto() {
    }


    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}

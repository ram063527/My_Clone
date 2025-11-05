package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>Data Transfer Object (DTO) for receiving customer details from a remote service.</p>
 *
 * <p>Used to fetch the remote service's internal ID for our Travel Agent customer.</p>
 **/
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

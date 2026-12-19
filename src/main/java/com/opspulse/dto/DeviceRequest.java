package com.opspulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data
public class DeviceRequest {
@NotBlank(message="Device id is required")
@Size(max=100)
private String deviceId;
@NotBlank(message="device name is rquired")
@Size(max=100)
private String name;
@NotBlank(message="location is required")
@Size(max=100)
private String location;
public String getDeviceId() {
	// TODO Auto-generated method stub
	return deviceId;
}






}

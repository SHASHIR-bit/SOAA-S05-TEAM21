package com.klef.ms.sdp.dto;


import com.klef.ms.sdp.enums.Roles;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class UserResponse {
	private String name;
	private String email;
	private Roles role;
	private boolean active;
	private long id;
	
	
	
	
	
	
}

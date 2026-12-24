package com.courseplatform.web.mapper;

import com.courseplatform.entity.Profile;
import com.courseplatform.entity.User;
import com.courseplatform.web.dto.request.ProfileRequest;
import com.courseplatform.web.dto.response.ProfileResponse;
import com.courseplatform.web.dto.response.UserBrief;
import com.courseplatform.web.dto.response.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public Profile toProfile(ProfileRequest request) {
        return new Profile(request.bio(), request.avatarUrl(), request.phone(), request.city());
    }

    public UserResponse toUser(User user) {
        ProfileResponse profile = null;
        if (user.getProfile() != null) {
            Profile userProfile = user.getProfile();
            profile = new ProfileResponse(userProfile.getBio(), userProfile.getAvatarUrl(),
                    userProfile.getPhone(), userProfile.getCity());
        }
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getCreatedAt(), profile);
    }

    public UserBrief toBrief(User user) {
        return new UserBrief(user.getId(), user.getName());
    }
}

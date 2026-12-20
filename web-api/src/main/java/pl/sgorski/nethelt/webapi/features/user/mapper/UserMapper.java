package pl.sgorski.nethelt.webapi.features.user.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.domain.UserIdentity;
import pl.sgorski.nethelt.webapi.features.user.dto.response.AdminUserResponse;
import pl.sgorski.nethelt.webapi.features.user.dto.response.DetailedUserResponse;
import pl.sgorski.nethelt.webapi.features.user.dto.response.UserIdentityResponse;
import pl.sgorski.nethelt.webapi.features.user.dto.response.UserResponse;

@Mapper(componentModel = "spring", uses = ProfileMapper.class)
public interface UserMapper {
  @Mapping(target = "role", expression = "java(user.getRole().getDisplayName())")
  UserResponse toResponse(User user);

  @Mapping(target = "role", expression = "java(user.getRole().getDisplayName())")
  @Mapping(target = "isLocal", expression = "java(user.isLocal())")
  DetailedUserResponse toDetailedResponse(User user);

  @Mapping(target = "username", source = "profile.username")
  @Mapping(
      target = "providers",
      expression =
          "java(user.getIdentities().stream().map(identity -> identity.getProvider().name()).sorted().toList())")
  @Mapping(target = "isLocal", expression = "java(user.isLocal())")
  AdminUserResponse toAdminResponse(User user);

  @Mapping(target = "provider", expression = "java(identity.getProvider().name())")
  UserIdentityResponse toIdentityResponse(UserIdentity identity);
}

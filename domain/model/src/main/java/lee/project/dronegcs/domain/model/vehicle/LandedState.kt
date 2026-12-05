package lee.project.dronegcs.domain.model.vehicle

/** 지상 = ON_GROUND, 공중 = TAKING_OFF·IN_AIR·LANDING. */
public enum class LandedState { ON_GROUND, TAKING_OFF, IN_AIR, LANDING, UNKNOWN }
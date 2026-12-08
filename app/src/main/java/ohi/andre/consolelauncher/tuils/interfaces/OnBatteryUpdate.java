package ohi.andre.consolelauncher.tuils.interfaces;

/**
 * Created by francescoandreuzzi on 04/08/2017.
 */

public interface OnBatteryUpdate {

    void update(float percentage);
    void update(float percentage, boolean charging);
    void onCharging();
    void onNotCharging();
}

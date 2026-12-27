package com.google.android.material.color;

import android.content.Context;
import android.content.res.loader.ResourcesLoader;

import java.util.Map;

public final class SignalColorResourcesLoader {

  private SignalColorResourcesLoader() {
  }

  public static boolean addResourcesLoaderToContext(Context context, Map<Integer, Integer> colorReplacementMap) {
    ResourcesLoader resourcesLoader = ColorResourcesLoaderCreator.create(context, colorReplacementMap);
    if (resourcesLoader == null) {
      return false;
    }
    context.getResources().addLoaders(resourcesLoader);
    return true;
  }
}

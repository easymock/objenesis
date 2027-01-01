/*
 * Copyright 2006-2027 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objenesis.instantiator.util;

import java.lang.ref.SoftReference;
import java.util.WeakHashMap;

import org.objenesis.strategy.InstantiatorStrategy;

/**
 * Lazily associates a value computed by an {@link InstantiatorStrategy} with a class.
 * <p>
 * {@code java.lang.ClassValue} is used when the platform provides it. A value then stays cached for as long as its
 * class is loaded. Otherwise (older Android versions), a map is used. Its values can be garbage collected while the
 * class is still loaded, in which case they are computed again.
 *
 * @param <T> the type of the computed value
 * @author Henri Tremblay
 */
public abstract class ClassValue<T> {

   private static final boolean JDK_CLASS_VALUE_AVAILABLE = isJdkClassValueAvailable();

   ClassValue() {
   }

   /**
    * Creates the implementation suited to the current platform.
    *
    * @param strategy strategy computing the values
    * @param <T> the type of the computed value
    * @return a new empty instance
    */
   public static <T> ClassValue<T> of(InstantiatorStrategy strategy) {
      // JdkClassValue must only be loaded when java.lang.ClassValue exists
      if(JDK_CLASS_VALUE_AVAILABLE) {
         return new JdkClassValue<>(strategy);
      }
      return new MapClassValue<>(strategy);
   }

   /**
    * Returns the value associated with the class, computing it if necessary. Threads racing on the same class might
    * each compute a value, but they will all receive the same one.
    *
    * @param type class to get a value for
    * @return value associated with the class
    */
   public abstract T get(Class<?> type);

   private static boolean isJdkClassValueAvailable() {
      try {
         Class.forName("java.lang.ClassValue");
         return true;
      }
      catch(ClassNotFoundException e) {
         return false;
      }
   }

   /** Implementation delegating to {@code java.lang.ClassValue} */
   static final class JdkClassValue<T> extends ClassValue<T> {

      private final java.lang.ClassValue<T> values;

      JdkClassValue(InstantiatorStrategy strategy) {
         this.values = new java.lang.ClassValue<T>() {
            @SuppressWarnings("unchecked")
            @Override
            protected T computeValue(Class<?> type) {
               return (T) strategy.newInstantiatorOf(type);
            }
         };
      }

      @Override
      public T get(Class<?> type) {
         return values.get(type);
      }
   }

   /**
    * Implementation for platforms without {@code java.lang.ClassValue}. Classes are weakly referenced and values
    * softly referenced. A value can then be computed again after being garbage collected.
    */
   static final class MapClassValue<T> extends ClassValue<T> {

      private final InstantiatorStrategy strategy;
      private final WeakHashMap<Class<?>, SoftReference<T>> values = new WeakHashMap<>();

      MapClassValue(InstantiatorStrategy strategy) {
         this.strategy = strategy;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get(Class<?> type) {
         synchronized(values) {
            T value = getCached(type);
            if(value != null) {
               return value;
            }
         }

         // computed outside the lock to not block the other threads
         T computed = (T) strategy.newInstantiatorOf(type);
         synchronized(values) {
            T value = getCached(type);
            if(value != null) {
               return value;
            }
            values.put(type, new SoftReference<>(computed));
            return computed;
         }
      }

      private T getCached(Class<?> type) {
         SoftReference<T> reference = values.get(type);
         return reference == null ? null : reference.get();
      }
   }
}

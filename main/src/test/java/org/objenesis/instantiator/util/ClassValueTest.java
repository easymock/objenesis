/*
 * Copyright 2006-2026 the original author or authors.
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

import org.junit.jupiter.api.Test;
import org.objenesis.instantiator.ObjectInstantiator;
import org.objenesis.strategy.InstantiatorStrategy;
import org.objenesis.strategy.StdInstantiatorStrategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * @author Henri Tremblay
 */
class ClassValueTest {

   private final InstantiatorStrategy strategy = new StdInstantiatorStrategy();

   @Test
   void of_usesJdkClassValueWhenAvailable() {
      assertInstanceOf(ClassValue.JdkClassValue.class, ClassValue.of(strategy));
   }

   @Test
   void jdkImplementation() {
      assertCachesPerClass(new ClassValue.JdkClassValue<>(strategy));
   }

   @Test
   void mapImplementation() {
      assertCachesPerClass(new ClassValue.MapClassValue<>(strategy));
   }

   private void assertCachesPerClass(ClassValue<ObjectInstantiator<?>> values) {
      ObjectInstantiator<?> first = values.get(First.class);
      ObjectInstantiator<?> second = values.get(Second.class);

      assertEquals(First.class, first.newInstance().getClass());
      assertEquals(Second.class, second.newInstance().getClass());
      assertSame(first, values.get(First.class));
      assertSame(second, values.get(Second.class));
   }

   private static class First {
   }

   private static class Second {
   }
}
